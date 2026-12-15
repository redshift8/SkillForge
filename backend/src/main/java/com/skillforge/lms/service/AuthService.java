package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.*;
import com.skillforge.lms.dto.response.*;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.*;
import com.skillforge.lms.security.JwtTokenProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Objects;

@Service
public class AuthService {
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private final String instructorInviteCodeHash;

    public AuthService(UserRepository userRepository,
                       StudentProfileRepository studentProfileRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       UserDetailsService userDetailsService,
                       @Value("${skillforge.auth.instructor-invite-code-hash:}") String instructorInviteCodeHash) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
        this.instructorInviteCodeHash = instructorInviteCodeHash;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        // ADMIN cannot self-register; must be granted by an existing admin.
        if (request.role() == UserRole.ROLE_ADMIN) {
            throw new AccessDeniedException("Регистрация администратора невозможна; роль выдаётся администратором");
        }
        if (request.role() == UserRole.ROLE_INSTRUCTOR && !hasValidInstructorInvite(request.instructorInviteCode())) {
            throw new AccessDeniedException("Для регистрации преподавателя нужен действительный код приглашения");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email уже зарегистрирован");
        }
        User user = User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(request.role())
                .build();
        userRepository.save(Objects.requireNonNull(user));
        if (request.role() == UserRole.ROLE_STUDENT) {
            StudentProfile profile = Objects.requireNonNull(StudentProfile.builder()
                    .user(user).level(1).currentXp(0).streakDays(0).build());
            studentProfileRepository.save(profile);
            user.setStudentProfile(profile);
        }
        UserDetails details = userDetailsService.loadUserByUsername(user.getEmail());
        String accessToken = Objects.requireNonNull(tokenProvider.generateToken(details));
        String refreshToken = Objects.requireNonNull(tokenProvider.generateRefreshToken(details));
        saveRefreshToken(user, refreshToken);
        return new AuthResponse(accessToken, refreshToken, Objects.requireNonNull(UserResponse.from(user)));
    }

    private void saveRefreshToken(User user, String refreshToken) {
        String jti = tokenProvider.getJti(refreshToken);
        RefreshToken token = RefreshToken.builder()
                .user(user)
                .jti(jti)
                .expiresAt(tokenProvider.getExpiration(refreshToken))
                .build();
        refreshTokenRepository.save(Objects.requireNonNull(token));
    }

    private boolean hasValidInstructorInvite(String candidate) {
        if (candidate == null || instructorInviteCodeHash.isBlank()) {
            return false;
        }
        // Support both plain text (for tests/backward compatibility) and bcrypt hash
        if (instructorInviteCodeHash.startsWith("$2a$") || instructorInviteCodeHash.startsWith("$2b$") || instructorInviteCodeHash.startsWith("$2y$")) {
            return passwordEncoder.matches(candidate, instructorInviteCodeHash);
        }
        // Plain text comparison (constant time)
        return MessageDigest.isEqual(
                candidate.getBytes(StandardCharsets.UTF_8),
                instructorInviteCodeHash.getBytes(StandardCharsets.UTF_8));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Неверный email или пароль"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Неверный email или пароль");
        }
        UserDetails details = userDetailsService.loadUserByUsername(user.getEmail());
        String accessToken = Objects.requireNonNull(tokenProvider.generateToken(details));
        String refreshToken = Objects.requireNonNull(tokenProvider.generateRefreshToken(details));
        saveRefreshToken(user, refreshToken);
        return new AuthResponse(accessToken, refreshToken, Objects.requireNonNull(UserResponse.from(user)));
    }

    public User getCurrentUser() {
        org.springframework.security.core.Authentication authentication =
                org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null) throw new ResourceNotFoundException("Пользователь не найден");
        return userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    public UserResponse me() {
        return UserResponse.from(getCurrentUser());
    }

    @Transactional
    public AuthResponse refresh(String refreshToken) {
        if (refreshToken == null || !tokenProvider.validateToken(refreshToken) || !tokenProvider.isRefreshToken(refreshToken)) {
            throw new BadCredentialsException("Недействительный refresh token");
        }
        String jti = tokenProvider.getJti(refreshToken);
        RefreshToken stored = refreshTokenRepository.findByJti(jti)
                .orElseThrow(() -> new BadCredentialsException("Refresh token не найден"));
        if (stored.isRevoked()) {
            refreshTokenRepository.revokeAllByUser(stored.getUser().getId());
            throw new BadCredentialsException("Refresh token отозван");
        }
        User user = stored.getUser();
        UserDetails details = userDetailsService.loadUserByUsername(user.getEmail());
        String newAccessToken = Objects.requireNonNull(tokenProvider.generateToken(details));
        String newRefreshToken = Objects.requireNonNull(tokenProvider.generateRefreshToken(details));
        refreshTokenRepository.revokeByJti(jti);
        saveRefreshToken(user, newRefreshToken);
        return new AuthResponse(newAccessToken, newRefreshToken, UserResponse.from(user));
    }

    @Transactional
    public void logout(String refreshToken) {
        if (refreshToken != null && tokenProvider.validateToken(refreshToken) && tokenProvider.isRefreshToken(refreshToken)) {
            String jti = tokenProvider.getJti(refreshToken);
            refreshTokenRepository.revokeByJti(jti);
        }
    }
}
