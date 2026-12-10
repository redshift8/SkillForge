package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.Assignment;
import com.skillforge.lms.entity.SubmissionStatus;
import java.time.OffsetDateTime;
import java.util.List;
public record AssignmentResponse(
        Long id, String title, String courseName, Integer maxXp, OffsetDateTime deadline,
        String description, String checklist, SubmissionStatus submissionStatus,
        List<SubmissionResponse> submissions) {
    public static AssignmentResponse summary(Assignment assignment, SubmissionStatus status) {
        return new AssignmentResponse(assignment.getId(), assignment.getTitle(), assignment.getCourse().getTitle(),
                assignment.getMaxXp(), assignment.getDeadline(), null, null, status, null);
    }
    public static AssignmentResponse detail(Assignment assignment, List<SubmissionResponse> submissions) {
        return new AssignmentResponse(assignment.getId(), assignment.getTitle(), assignment.getCourse().getTitle(),
                assignment.getMaxXp(), assignment.getDeadline(), assignment.getDescription(), assignment.getChecklist(),
                null, submissions);
    }
}
