package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.*;
import com.skillforge.lms.dto.response.SubmissionResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class SubmissionService {
    private final SubmissionRepository submissionRepository;
    private final SubmissionAttachmentRepository attachmentRepository;
    private final AssignmentService assignmentService;
    private final AuthService authService;
    private final GamificationService gamificationService;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final QuestEngineService questEngineService;

    @Transactional
    public SubmissionResponse submit(SubmissionRequest request) {
        User student = authService.getCurrentUser();
        Assignment assignment = assignmentService.getById(
                Objects.requireNonNull(request.assignmentId(), "assignmentId"));
        Submission previous = submissionRepository
                .findTopByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, student).orElse(null);
        if (previous != null && previous.getStatus() != SubmissionStatus.NEEDS_REVISION) {
            throw new BadRequestException("Повторно отправить можно только работу со статусом NEEDS_REVISION");
        }
        if (previous != null) previous.setIsLatest(false);

        int attempt = previous == null ? 1 : previous.getAttemptNumber() + 1;
        Submission submission = Submission.builder()
                .assignment(assignment).student(student).studentComment(request.studentComment())
                .status(SubmissionStatus.PENDING).attemptNumber(attempt).isLatest(true)
                .submittedAt(OffsetDateTime.now(ZoneId.of("Asia/Almaty"))).build();
        final Submission savedSubmission = submissionRepository.save(Objects.requireNonNull(submission));

        if (request.attachments() != null) {
            request.attachments().forEach(a -> attachmentRepository.save(Objects.requireNonNull(
                    SubmissionAttachment.builder().submission(savedSubmission)
                            .artifactType(a.artifactType()).url(a.url()).build())));
        }
        gamificationService.updateStreak(student);
        questEngineService.recordSubmission(student);
        activityLogRepository.save(Objects.requireNonNull(ActivityLog.builder()
                .user(student).activityType("SUBMISSION").details("Сдана работа: " + assignment.getTitle()).build()));
        return SubmissionResponse.from(savedSubmission, attachmentResponses(savedSubmission));
    }

    @Transactional(readOnly = true)
    public List<SubmissionResponse> pending(Long courseId) {
        User instructor = authService.getCurrentUser();
        List<Submission> submissions = submissionRepository
                .findByStatusAndAssignment_Course_InstructorOrderBySubmittedAtAsc(
                        SubmissionStatus.PENDING, instructor);
        return submissions.stream()
                .filter(s -> courseId == null || s.getAssignment().getCourse().getId().equals(courseId))
                .map(s -> SubmissionResponse.from(s, attachmentResponses(s))).toList();
    }

    @Transactional(readOnly = true)
    public long pendingCountForInstructor() {
        return submissionRepository.countByStatusAndAssignment_Course_Instructor(
                SubmissionStatus.PENDING, authService.getCurrentUser());
    }

    @Transactional
    public SubmissionResponse grade(Long id, GradeRequest request) {
        Submission submission = submissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Сдача не найдена"));
        User instructor = authService.getCurrentUser();
        if (submission.getAssignment().getCourse().getInstructor() == null
                || !submission.getAssignment().getCourse().getInstructor().getId().equals(instructor.getId())) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Можно оценивать только работы в собственных курсах");
        }
        if (submission.getStatus() != SubmissionStatus.PENDING) {
            throw new BadRequestException("Оценить можно только сдачу со статусом PENDING");
        }
        if (request.status() != SubmissionStatus.GRADED && request.status() != SubmissionStatus.NEEDS_REVISION) {
            throw new BadRequestException("Допустимы только статусы GRADED и NEEDS_REVISION");
        }
        if (request.xpAwarded() < 0 || request.xpAwarded() > submission.getAssignment().getMaxXp()) {
            throw new BadRequestException("XP должен быть в диапазоне от 0 до maxXp задания");
        }
        submission.setGrade(request.grade());
        int awardedXp = request.xpAwarded();
        submission.setXpAwarded(awardedXp);
        submission.setStatus(request.status());
        submission.setInstructorFeedback(request.instructorFeedback());
        submission = submissionRepository.save(submission);

        gamificationService.awardXp(submission.getStudent(), submission.getAssignment(),
                awardedXp, "Оценка лабораторной работы");
        notificationRepository.save(Objects.requireNonNull(Notification.builder()
                .user(submission.getStudent()).title("Работа оценена")
                .message((request.status() == SubmissionStatus.NEEDS_REVISION ? "Работа возвращена на доработку. " : "")
                        + "Начислено " + awardedXp + " XP").build()));
        activityLogRepository.save(Objects.requireNonNull(ActivityLog.builder()
                .user(submission.getStudent()).activityType("GRADE")
                .details("Оценка выставлена: " + request.grade()).build()));
        return SubmissionResponse.from(submission, attachmentResponses(submission));
    }

    private List<SubmissionResponse.AttachmentResponse> attachmentResponses(Submission submission) {
        return attachmentRepository.findBySubmission(submission).stream()
                .map(a -> new SubmissionResponse.AttachmentResponse(a.getArtifactType(), a.getUrl()))
                .toList();
    }
}
