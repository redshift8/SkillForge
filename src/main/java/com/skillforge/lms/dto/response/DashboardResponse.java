package com.skillforge.lms.dto.response;
import java.util.List;
import java.util.Map;
public record DashboardResponse(
        Object user,
        List<QuestProgressResponse> activeQuests,
        List<AssignmentResponse> assignments,
        List<Map<String, Object>> recentActivity,
        long unreadNotificationsCount,
        List<CourseResponse> courses,
        List<StudentGroupResponse> groups,
        long pendingSubmissionsCount) {}
