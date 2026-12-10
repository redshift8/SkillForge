package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.QuestProgressResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.repository.ActivityLogRepository;
import com.skillforge.lms.repository.NotificationRepository;
import com.skillforge.lms.repository.QuestProgressRepository;
import com.skillforge.lms.repository.QuestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class QuestEngineService {
    private final QuestRepository questRepository;
    private final QuestProgressRepository questProgressRepository;
    private final AuthService authService;
    private final GamificationService gamificationService;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;

    @Transactional
    public List<QuestProgressResponse> list() {
        User student = authService.getCurrentUser();
        return questRepository.findAll().stream().map(quest ->
                questProgressRepository.findByStudentAndQuest(student, quest)
                        .orElseGet(() -> questProgressRepository.save(Objects.requireNonNull(QuestProgress.builder()
                                .student(student).quest(quest).currentProgress(0).completed(false).build()))))
                .map(QuestProgressResponse::from).toList();
    }

    @Transactional
    public void recordSubmission(User student) {
        for (Quest quest : questRepository.findAll()) {
            if (!tracksSubmission(quest.getType()) || quest.getTargetCount() == null) {
                continue;
            }
            QuestProgress progress = questProgressRepository.findByStudentAndQuest(student, quest)
                    .orElseGet(() -> QuestProgress.builder()
                            .student(student).quest(quest).currentProgress(0).completed(false).build());
            if (Boolean.TRUE.equals(progress.getCompleted())) {
                continue;
            }

            int currentProgress = progress.getCurrentProgress() == null ? 0 : progress.getCurrentProgress();
            int nextProgress = Math.min(currentProgress + 1, quest.getTargetCount());
            progress.setCurrentProgress(nextProgress);
            if (nextProgress >= quest.getTargetCount()) {
                progress.setCompleted(true);
                gamificationService.awardQuestXp(student, quest,
                        quest.getRewardXp() == null ? 0 : quest.getRewardXp());
                notificationRepository.save(Objects.requireNonNull(Notification.builder()
                        .user(student).title("Квест завершен")
                        .message("Вы завершили квест «" + quest.getTitle() + "»").build()));
                activityLogRepository.save(Objects.requireNonNull(ActivityLog.builder()
                        .user(student).activityType("QUEST_COMPLETED")
                        .details("Завершен квест: " + quest.getTitle()).build()));
            }
            questProgressRepository.save(progress);
        }
    }

    private boolean tracksSubmission(String type) {
        if (type == null) {
            return false;
        }
        String normalized = type.trim().toUpperCase();
        return normalized.contains("SUBMISSION")
                || normalized.contains("ASSIGNMENT")
                || normalized.contains("LAB");
    }
}
