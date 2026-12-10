package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.NotificationResponse;
import com.skillforge.lms.entity.Notification;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository notificationRepository;
    private final AuthService authService;

    public List<NotificationResponse> list() {
        User user = authService.getCurrentUser();
        return notificationRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(NotificationResponse::from).toList();
    }

    @Transactional
    public void readAll() {
        User user = authService.getCurrentUser();
        List<Notification> notifications = notificationRepository.findByUserOrderByCreatedAtDesc(user);
        notifications.forEach(n -> n.setIsRead(true));
        notificationRepository.saveAll(notifications);
    }

    public long unreadCount(User user) {
        return notificationRepository.countByUserAndIsReadFalse(user);
    }
}
