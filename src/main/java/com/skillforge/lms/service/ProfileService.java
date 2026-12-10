package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.*;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProfileService {
    private final AuthService authService;
    private final StudentProfileRepository profileRepository;
    private final BadgeRepository badgeRepository;
    private final StudentBadgeRepository studentBadgeRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final ActivityLogRepository activityLogRepository;

    @Transactional(readOnly = true)
    public ProfileResponse getProfile() {
        User user = authService.getCurrentUser();
        StudentProfile profile = profileRepository.findByUser(user)
                .orElseThrow(() -> new IllegalStateException("Student profile not found"));
        Set<Long> unlocked = new HashSet<>();
        studentBadgeRepository.findByStudent(user).forEach(sb -> unlocked.add(sb.getBadge().getId()));
        List<ProfileResponse.BadgeResponse> badges = badgeRepository.findAll().stream()
                .map(b -> new ProfileResponse.BadgeResponse(b.getId(), b.getName(), b.getDescription(),
                        b.getIcon(), unlocked.contains(b.getId())))
                .toList();
        List<XpTransactionResponse> xp = xpTransactionRepository.findByStudentOrderByCreatedAtDesc(user).stream()
                .map(XpTransactionResponse::from).toList();
        ZoneId zone = ZoneId.of("Asia/Almaty");
        Map<String, Map<String, Object>> activityByDate = new TreeMap<>(Comparator.reverseOrder());
        activityLogRepository.findByUserOrderByCreatedAtDesc(user).forEach(log -> {
            String date = log.getCreatedAt().atZoneSameInstant(zone).toLocalDate().toString();
            Map<String, Object> day = activityByDate.computeIfAbsent(date, key -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("date", key);
                value.put("activityCount", 0);
                value.put("xpEarned", 0);
                return value;
            });
            day.put("activityCount", (Integer) day.get("activityCount") + 1);
        });
        xpTransactionRepository.findByStudentOrderByCreatedAtDesc(user).forEach(transaction -> {
            String date = transaction.getCreatedAt().atZoneSameInstant(zone).toLocalDate().toString();
            Map<String, Object> day = activityByDate.computeIfAbsent(date, key -> {
                Map<String, Object> value = new LinkedHashMap<>();
                value.put("date", key);
                value.put("activityCount", 0);
                value.put("xpEarned", 0);
                return value;
            });
            day.put("xpEarned", (Integer) day.get("xpEarned") + transaction.getAmount());
        });
        List<Map<String, Object>> activity = activityByDate.values().stream().toList();
        return new ProfileResponse(UserResponse.from(user),
                new StudentProfileResponse(profile.getLevel(), profile.getCurrentXp(), profile.getStreakDays(),
                        profile.getLastActivityDate()),
                badges, xp, activity);
    }
}
