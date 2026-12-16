package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.*;
import com.skillforge.lms.dto.response.JudgeResultResponse;
import com.skillforge.lms.dto.response.SubmissionResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    private final AssignmentRepository assignmentRepository;
    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final AssignmentService assignmentService;
    private final AuthService authService;
    private final GamificationService gamificationService;
    private final NotificationRepository notificationRepository;
    private final ActivityLogRepository activityLogRepository;
    private final QuestEngineService questEngineService;
    private final JudgeService judgeService;
    private final TestCaseRepository testCaseRepository;

    /** Лимит попыток авто-пересдачи после NEEDS_REVISION. */
    private static final int MAX_ATTEMPTS = 20;

    @Transactional
    public SubmissionResponse submit(SubmissionRequest request) {
        User student = authService.getCurrentUser();
        // Блокируем строку задания: параллельные сдачи одного студента выполняются последовательно
        Assignment assignment = assignmentRepository.findByIdForUpdate(
                        Objects.requireNonNull(request.assignmentId(), "assignmentId"))
                .orElseThrow(() -> new ResourceNotFoundException("Задание не найдено"));
        if (student.getRole() == UserRole.ROLE_STUDENT
                && !courseEnrollmentRepository.existsByCourseAndStudent(assignment.getCourse(), student)) {
            throw new org.springframework.security.access.AccessDeniedException("Вы не записаны на курс этого задания");
        }
        OffsetDateTime now = OffsetDateTime.now(ZoneId.of("Asia/Almaty"));
        if (assignment.getDeadline() != null && now.isAfter(assignment.getDeadline())) {
            throw new BadRequestException("Срок сдачи задания истёк");
        }
        Submission previous = submissionRepository
                .findTopByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, student).orElse(null);
        if (previous != null && previous.getStatus() != SubmissionStatus.NEEDS_REVISION) {
            throw new BadRequestException("Повторно отправить можно только работу со статусом NEEDS_REVISION");
        }
        if (previous != null) previous.setIsLatest(false);

        int attempt = previous == null ? 1 : previous.getAttemptNumber() + 1;
        if (attempt > MAX_ATTEMPTS) {
            throw new BadRequestException("Исчерпан лимит попыток (" + MAX_ATTEMPTS + "); обратитесь к преподавателю");
        }
        boolean autoJudge = request.code() != null && !request.code().isBlank();
        List<TestCase> tests = autoJudge
                ? testCaseRepository.findByAssignmentIdOrderByOrderIndexAsc(assignment.getId())
                : List.of();
        if (autoJudge && tests.isEmpty()
                && (request.studentComment() == null || request.studentComment().isBlank())) {
            throw new BadRequestException("У задания нет тест-кейсов: укажите ссылку на репозиторий");
        }
        Submission submission = Submission.builder()
                .assignment(assignment).student(student).studentComment(request.studentComment())
                .code(request.code())
                .status(SubmissionStatus.PENDING).attemptNumber(attempt).isLatest(true)
                .submittedAt(now).build();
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

        if (autoJudge && !tests.isEmpty()) {
            JudgeResultResponse judge = judgeService.judge(request.code(), tests);
            int xp = (int) Math.round(judge.passed() * assignment.getMaxXp() / (double) judge.total());
            savedSubmission.setGrade(judge.passed());
            savedSubmission.setXpAwarded(xp);
            savedSubmission.setStatus(judge.passed() == judge.total()
                    ? SubmissionStatus.GRADED : SubmissionStatus.NEEDS_REVISION);
            String feedback = "Автопроверка: пройдено " + judge.passed() + " из " + judge.total()
                    + " тестов, +" + xp + " XP";
            if (judge.compileError() != null && !judge.compileError().isBlank()) {
                feedback = "Ошибка компиляции:\n" + judge.compileError() + "\n" + feedback;
            }
            savedSubmission.setInstructorFeedback(feedback);
            submissionRepository.save(savedSubmission);
            gamificationService.awardXp(student, assignment, xp, "Автопроверка");
            notificationRepository.save(Objects.requireNonNull(Notification.builder()
                    .user(student).title("Автопроверка выполнена")
                    .message(assignment.getTitle() + ": " + judge.passed() + "/" + judge.total()
                            + " тестов, +" + xp + " XP").build()));
            return SubmissionResponse.from(savedSubmission, attachmentResponses(savedSubmission), judge);
        }
        return SubmissionResponse.from(savedSubmission, attachmentResponses(savedSubmission));
    }

    @Transactional(readOnly = true)
    public Page<SubmissionResponse> pending(Long courseId, Pageable pageable) {
        User instructor = authService.getCurrentUser();
        Page<Submission> submissions = submissionRepository
                .findByStatusAndAssignment_Course_InstructorOrderBySubmittedAtAsc(
                        SubmissionStatus.PENDING, instructor, pageable);
        List<SubmissionResponse> filtered = submissions.stream()
                .filter(s -> courseId == null || s.getAssignment().getCourse().getId().equals(courseId))
                .map(s -> SubmissionResponse.from(s, attachmentResponses(s)))
                .toList();
        return new org.springframework.data.domain.PageImpl<>(filtered, pageable, submissions.getTotalElements());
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
