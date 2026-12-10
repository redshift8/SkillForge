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
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;
    private final UserDetailsService userDetailsService;
    private final String instructorInviteCode;

    public AuthService(UserRepository userRepository,
                       StudentProfileRepository studentProfileRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider tokenProvider,
                       UserDetailsService userDetailsService,
                       @Value("${skillforge.auth.instructor-invite-code:}") String instructorInviteCode) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenProvider = tokenProvider;
        this.userDetailsService = userDetailsService;
        this.instructorInviteCode = instructorInviteCode;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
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
        return new AuthResponse(Objects.requireNonNull(tokenProvider.generateToken(details)),
                Objects.requireNonNull(UserResponse.from(user)));
    }

    private boolean hasValidInstructorInvite(String candidate) {
        return candidate != null
                && !instructorInviteCode.isBlank()
                && MessageDigest.isEqual(
                        candidate.getBytes(StandardCharsets.UTF_8),
                        instructorInviteCode.getBytes(StandardCharsets.UTF_8));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Неверный email или пароль"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Неверный email или пароль");
        }
        UserDetails details = userDetailsService.loadUserByUsername(user.getEmail());
        return new AuthResponse(Objects.requireNonNull(tokenProvider.generateToken(details)),
                Objects.requireNonNull(UserResponse.from(user)));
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
}
