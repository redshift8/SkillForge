package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.AssignmentRequest;
import com.skillforge.lms.dto.response.AssignmentResponse;
import com.skillforge.lms.dto.response.SubmissionResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.AssignmentRepository;
import com.skillforge.lms.repository.SubmissionAttachmentRepository;
import com.skillforge.lms.repository.SubmissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class AssignmentService {
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final SubmissionAttachmentRepository attachmentRepository;
    private final CourseService courseService;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public List<AssignmentResponse> list(Long courseId, SubmissionStatus status) {
        User user = authService.getCurrentUser();
        List<Assignment> assignments = courseId == null
                ? assignmentRepository.findAll()
                : assignmentRepository.findByCourse(courseService.getById(courseId));
        return assignments.stream()
                .map(assignment -> {
                    Submission latest = submissionRepository
                            .findTopByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, user).orElse(null);
                    SubmissionStatus submissionStatus = latest == null ? null : latest.getStatus();
                    return new AssignmentWithStatus(assignment, submissionStatus);
                })
                .filter(item -> status == null || item.status() == status)
                .map(item -> AssignmentResponse.summary(item.assignment(), item.status()))
                .toList();
    }

    @Transactional(readOnly = true)
    public AssignmentResponse detail(@NonNull Long id) {
        Assignment assignment = getById(id);
        User user = authService.getCurrentUser();
        List<SubmissionResponse> submissions = submissionRepository
                .findByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, user)
                .stream().map(s -> SubmissionResponse.from(s, attachmentResponses(s))).toList();
        return AssignmentResponse.detail(assignment, submissions);
    }

    @Transactional
    public AssignmentResponse create(AssignmentRequest request) {
        Course course = courseService.getById(Objects.requireNonNull(request.courseId(), "courseId"));
        User instructor = authService.getCurrentUser();
        if (course.getInstructor() == null || !course.getInstructor().getId().equals(instructor.getId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Можно создавать задания только в собственном курсе");
        }
        Assignment assignment = Assignment.builder()
                .course(course).title(request.title()).description(request.description())
                .checklist(request.checklist()).maxXp(request.maxXp() == null ? 100 : request.maxXp())
                .deadline(request.deadline()).build();
        Assignment saved = assignmentRepository.save(Objects.requireNonNull(assignment));
        return AssignmentResponse.detail(saved, List.of());
    }

    public Assignment getById(@NonNull Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Задание не найдено"));
    }

    public List<SubmissionResponse.AttachmentResponse> attachmentResponses(Submission submission) {
        return attachmentRepository.findBySubmission(submission).stream()
                .map(a -> new SubmissionResponse.AttachmentResponse(a.getArtifactType(), a.getUrl()))
                .toList();
    }

    private record AssignmentWithStatus(Assignment assignment, SubmissionStatus status) {}
}
