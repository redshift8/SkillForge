package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.*;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.repository.ActivityLogRepository;
import com.skillforge.lms.repository.StudentGroupRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private final AuthService authService;
    private final QuestEngineService questEngineService;
    private final AssignmentService assignmentService;
    private final NotificationService notificationService;
    private final CourseService courseService;
    private final ActivityLogRepository activityLogRepository;
    private final StudentGroupRepository groupRepository;
    private final SubmissionService submissionService;

    public DashboardResponse studentDashboard() {
        User user = authService.getCurrentUser();
        List<Map<String, Object>> activity = activityLogRepository.findTop10ByUserOrderByCreatedAtDesc(user).stream()
                .map(log -> {
                    Map<String, Object> item = new LinkedHashMap<String, Object>();
                    item.put("activityType", log.getActivityType());
                    item.put("details", log.getDetails());
                    item.put("createdAt", log.getCreatedAt());
                    return item;
                }).toList();
        return new DashboardResponse(UserResponse.from(user),
                questEngineService.list(PageRequest.of(0, 10)).getContent(),
                assignmentService.list(null, null, PageRequest.of(0, 5)).getContent(), activity,
                notificationService.unreadCount(user), List.of(), List.of(),
                0);
    }

    public DashboardResponse instructorDashboard() {
        User user = authService.getCurrentUser();
        return new DashboardResponse(UserResponse.from(user), List.of(), List.of(),
                List.of(), notificationService.unreadCount(user),
                courseService.list(PageRequest.of(0, 10)).getContent(),
                groupRepository.findByInstructor(user).stream().map(StudentGroupResponse::from).toList(),
                submissionService.pendingCountForInstructor());
    }
}
