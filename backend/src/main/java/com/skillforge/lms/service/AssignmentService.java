package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.AssignmentRequest;
import com.skillforge.lms.dto.request.JudgeConfigRequest;
import com.skillforge.lms.dto.response.AssignmentResponse;
import com.skillforge.lms.dto.response.SubmissionResponse;
import com.skillforge.lms.dto.response.TestCaseResponse;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.AssignmentRepository;
import com.skillforge.lms.repository.CourseEnrollmentRepository;
import com.skillforge.lms.repository.SubmissionAttachmentRepository;
import com.skillforge.lms.repository.SubmissionRepository;
import com.skillforge.lms.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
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
    private final TestCaseRepository testCaseRepository;
    private final CourseService courseService;
    private final AuthService authService;
    private final CourseEnrollmentRepository courseEnrollmentRepository;

    /** Студент видит задания только курсов, на которые записан. Инструкторы и админ — без ограничений. */
    private void assertCanViewCourse(Course course, User user) {
        if (user.getRole() == UserRole.ROLE_STUDENT
                && !courseEnrollmentRepository.existsByCourseAndStudent(course, user)) {
            throw new org.springframework.security.access.AccessDeniedException("Вы не записаны на этот курс");
        }
    }

    @Transactional(readOnly = true)
    public Page<AssignmentResponse> list(Long courseId, SubmissionStatus status, Pageable pageable) {
        User user = authService.getCurrentUser();
        Page<Assignment> assignments;
        if (courseId != null) {
            Course course = courseService.getById(courseId);
            assertCanViewCourse(course, user);
            assignments = assignmentRepository.findByCourseWithCourse(course, pageable);
        } else if (user.getRole() == UserRole.ROLE_STUDENT) {
            var courses = courseEnrollmentRepository.findCoursesByStudent(user);
            assignments = courses.isEmpty()
                    ? Page.empty(pageable)
                    : assignmentRepository.findByCourseIn(courses, pageable);
        } else if (user.getRole() == UserRole.ROLE_INSTRUCTOR) {
            var instructorAssignments = assignmentRepository.findByInstructorWithCourse(user);
            int start = (int) pageable.getOffset();
            int end = Math.min(start + pageable.getPageSize(), instructorAssignments.size());
            assignments = new org.springframework.data.domain.PageImpl<>(
                    instructorAssignments.subList(start, end), pageable, instructorAssignments.size());
        } else {
            assignments = assignmentRepository.findAll(pageable);
        }
        return new PageImpl<>(
                assignments.stream()
                        .map(assignment -> {
                            Submission latest = submissionRepository
                                    .findTopByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, user).orElse(null);
                            SubmissionStatus submissionStatus = latest == null ? null : latest.getStatus();
                            return AssignmentResponse.summary(assignment, submissionStatus);
                        })
                        .filter(response -> status == null || response.submissionStatus() == status)
                        .toList(),
                pageable, assignments.getTotalElements());
    }

    @Transactional(readOnly = true)
    public AssignmentResponse detail(@NonNull Long id) {
        Assignment assignment = getById(id);
        User user = authService.getCurrentUser();
        assertCanViewCourse(assignment.getCourse(), user);
        List<SubmissionResponse> submissions = submissionRepository
                .findByAssignmentAndStudentOrderByAttemptNumberDesc(assignment, user)
                .stream().map(s -> SubmissionResponse.from(s, attachmentResponses(s))).toList();
        SubmissionStatus latestStatus = submissions.isEmpty()
                ? null
                : submissions.get(0).status();
        boolean privileged = user.getRole() == UserRole.ROLE_ADMIN
                || (assignment.getCourse().getInstructor() != null
                    && assignment.getCourse().getInstructor().getId().equals(user.getId()));
        List<TestCaseResponse> tests = TestCaseResponse.from(
                testCaseRepository.findByAssignmentIdOrderByOrderIndexAsc(id));
        if (!privileged) {
            // Скрытые тесты: студент не должен видеть ни ожидаемый вывод, ни входные данные
            tests = tests.stream().map(t -> Boolean.TRUE.equals(t.isHidden())
                    ? new TestCaseResponse(t.id(), null, null, t.orderIndex(), true)
                    : t).toList();
        }
        return AssignmentResponse.detail(assignment, latestStatus, submissions,
                assignment.getStarterCode(), tests);
    }

    /** Настройка автопроверки: стартовый код + тест-кейсы (полная замена). Инструктор-владелец или админ. */
    @Transactional
    public AssignmentResponse updateJudgeConfig(@NonNull Long id, JudgeConfigRequest request) {
        Assignment assignment = getById(id);
        User user = authService.getCurrentUser();
        boolean isAdmin = user.getRole() == UserRole.ROLE_ADMIN;
        boolean isOwner = assignment.getCourse().getInstructor() != null
                && assignment.getCourse().getInstructor().getId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "Настраивать автопроверку может только инструктор курса или администратор");
        }
        assignment.setStarterCode(request.starterCode());
        assignmentRepository.save(assignment);
        testCaseRepository.deleteByAssignmentId(id);
        testCaseRepository.flush();
        if (request.testCases() != null) {
            int order = 0;
            for (JudgeConfigRequest.TestCaseRequest tc : request.testCases()) {
                testCaseRepository.save(TestCase.builder()
                        .assignment(assignment)
                        .inputData(tc.inputData())
                        .expectedOutput(tc.expectedOutput())
                        .orderIndex(tc.orderIndex() == null ? order : tc.orderIndex())
                        .isHidden(tc.isHidden() != null && tc.isHidden())
                        .build());
                order++;
            }
        }
        return detail(id);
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
        return AssignmentResponse.detail(saved, null, List.of());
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
