package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.NotificationResponse;
import com.skillforge.lms.service.NotificationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class NotificationController {
    private final NotificationService notificationService;

    @GetMapping
    public List<NotificationResponse> notifications() {
        return notificationService.list();
    }

    @PatchMapping("/read-all")
    public Map<String, String> readAll() {
        notificationService.readAll();
        return Map.of("status", "OK");
    }
}
