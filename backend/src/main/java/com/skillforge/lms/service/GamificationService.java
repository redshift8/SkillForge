package com.skillforge.lms.service;

import com.skillforge.lms.entity.*;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class GamificationService {
    private static final ZoneId ALMATY = ZoneId.of("Asia/Almaty");

    private final StudentProfileRepository studentProfileRepository;
    private final XpTransactionRepository xpTransactionRepository;
    private final BadgeRepository badgeRepository;
    private final StudentBadgeRepository studentBadgeRepository;

    @Transactional
    public int awardXp(User student, Assignment assignment, int requestedXp, String reason) {
        return awardXp(student, "ASSIGNMENT", assignment.getId(), assignment, requestedXp, reason);
    }

    @Transactional
    public int awardQuestXp(User student, Quest quest, int requestedXp) {
        return awardXp(student, "QUEST", quest.getId(), null, requestedXp, "Завершение квеста: " + quest.getTitle());
    }

    private int awardXp(User student, String sourceType, Long sourceId, Assignment assignment,
                        int requestedXp, String reason) {
        Optional<XpTransaction> previous = xpTransactionRepository
                .findByStudentAndSourceTypeAndSourceId(student, sourceType, sourceId);
        if (previous.isEmpty() && assignment != null) {
            previous = xpTransactionRepository.findByStudentAndAssignment(student, assignment);
        }
        int previouslyAwarded = previous
                .map((@NonNull XpTransaction transaction) -> transaction.getAmount()).orElse(0);
        int diff = requestedXp - previouslyAwarded;
        if (diff <= 0) return 0;

        // Atomic XP update to prevent race conditions
        int updatedRows = studentProfileRepository.addXp(student.getId(), diff);
        if (updatedRows == 0) {
            throw new IllegalStateException("Student profile not found");
        }

        StudentProfile profile = studentProfileRepository.findByUser(student)
                .orElseThrow(() -> new IllegalStateException("Student profile not found"));

        // Recalculate level after XP update
        while (profile.getCurrentXp() >= profile.getLevel() * 500) {
            profile.setLevel(profile.getLevel() + 1);
        }
        studentProfileRepository.save(profile);

        if (previous.isPresent()) {
            XpTransaction transaction = previous.get();
            transaction.setAmount(requestedXp);
            transaction.setReason(reason);
            transaction.setSourceType(sourceType);
            transaction.setSourceId(sourceId);
            xpTransactionRepository.save(transaction);
        } else {
            xpTransactionRepository.save(Objects.requireNonNull(XpTransaction.builder()
                    .student(student).assignment(assignment).sourceType(sourceType)
                    .sourceId(sourceId).amount(diff).reason(reason).build()));
        }
        unlockBadges(student, profile);
        return diff;
    }

    public void updateStreak(User student) {
        StudentProfile profile = studentProfileRepository.findByUser(student)
                .orElseThrow(() -> new IllegalStateException("Student profile not found"));
        LocalDate today = LocalDate.now(ALMATY);
        LocalDate last = profile.getLastActivityDate();
        if (last == null) {
            profile.setStreakDays(1);
        } else if (last.equals(today)) {
            // Already counted for today.
        } else if (last.equals(today.minusDays(1))) {
            profile.setStreakDays(profile.getStreakDays() + 1);
        } else {
            profile.setStreakDays(1);
        }
        profile.setLastActivityDate(today);
        studentProfileRepository.save(profile);
    }

    private void unlockBadges(User student, StudentProfile profile) {
        for (Badge badge : badgeRepository.findAll()) {
            if (badge.getRequiredXp() != null && profile.getCurrentXp() >= badge.getRequiredXp()
                    && !studentBadgeRepository.existsByStudentAndBadge(student, badge)) {
                studentBadgeRepository.save(Objects.requireNonNull(
                        StudentBadge.builder().student(student).badge(badge).build()));
            }
        }
    }
}
