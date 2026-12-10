package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.Notification;
import java.time.OffsetDateTime;
public record NotificationResponse(Long id, String title, String message, Boolean isRead, OffsetDateTime createdAt) {
    public static NotificationResponse from(Notification notification) {
        return new NotificationResponse(notification.getId(), notification.getTitle(), notification.getMessage(),
                notification.getIsRead(), notification.getCreatedAt());
    }
}
