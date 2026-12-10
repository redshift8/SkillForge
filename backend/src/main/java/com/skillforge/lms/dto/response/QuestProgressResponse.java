package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.QuestProgress;
public record QuestProgressResponse(Long id, String title, String type, Integer currentProgress,
                                    Integer targetCount, Integer rewardXp, Boolean isCompleted) {
    public static QuestProgressResponse from(QuestProgress progress) {
        return new QuestProgressResponse(progress.getQuest().getId(), progress.getQuest().getTitle(),
                progress.getQuest().getType(), progress.getCurrentProgress(),
                progress.getQuest().getTargetCount(), progress.getQuest().getRewardXp(), progress.getCompleted());
    }
}
