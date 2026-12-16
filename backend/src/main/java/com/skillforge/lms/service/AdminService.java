package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.*;
import com.skillforge.lms.dto.response.*;
import com.skillforge.lms.entity.*;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CourseRepository courseRepository;
    private final AssignmentRepository assignmentRepository;
    private final SubmissionRepository submissionRepository;
    private final QuestRepository questRepository;
    private final CourseService courseService;
    private final PasswordEncoder passwordEncoder;

    // ---- Users ----

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        return userRepository.findAllBy().stream().map(UserResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUser(Long id) {
        return userRepository.findById(id).map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
    }

    @Transactional
    public UserResponse createUser(AdminUserRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email уже зарегистрирован");
        }
        User user = userRepository.save(User.builder()
                .email(request.email())
                .passwordHash(passwordEncoder.encode(request.password()))
                .firstName(request.firstName())
                .lastName(request.lastName())
                .role(request.role())
                .build());
        if (request.role() == UserRole.ROLE_STUDENT) {
            StudentProfile profile = studentProfileRepository.save(StudentProfile.builder()
                    .user(user).level(1).currentXp(0).streakDays(0).build());
            user.setStudentProfile(profile);
        }
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse changeUserRole(Long id, AdminUserRoleRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (user.getRole() == UserRole.ROLE_ADMIN && request.role() != UserRole.ROLE_ADMIN) {
            long admins = userRepository.countByRole(UserRole.ROLE_ADMIN);
            if (admins <= 1) {
                throw new BadRequestException("Нельзя понизить последнего администратора");
            }
        }
        user.setRole(request.role());
        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (user.getRole() == UserRole.ROLE_ADMIN) {
            throw new BadRequestException("Нельзя удалить администратора");
        }
        userRepository.delete(user);
    }

    // ---- Courses (admin can modify any) ----

    @Transactional(readOnly = true)
    public List<CourseResponse> listCourses() {
        return courseRepository.findAll().stream().map(CourseResponse::from).toList();
    }

    @Transactional
    public CourseResponse updateCourse(Long id, AdminCourseUpdate request) {
        Course course = courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Курс не найден"));
        if (request.code() != null) course.setCode(request.code());
        if (request.title() != null) course.setTitle(request.title());
        if (request.description() != null) course.setDescription(request.description());
        if (request.semester() != null) course.setSemester(request.semester());
        return CourseResponse.from(courseRepository.save(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        if (!courseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Курс не найден");
        }
        courseRepository.deleteById(id);
    }

    // ---- Assignments (admin can modify any) ----

    @Transactional(readOnly = true)
    public List<AssignmentResponse> listAssignments() {
        return assignmentRepository.findAll().stream()
                .map(a -> AssignmentResponse.summary(a, null)).toList();
    }

    @Transactional
    public AssignmentResponse updateAssignment(Long id, AdminAssignmentUpdate request) {
        Assignment assignment = assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Задание не найдено"));
        if (request.title() != null) assignment.setTitle(request.title());
        if (request.description() != null) assignment.setDescription(request.description());
        if (request.checklist() != null) assignment.setChecklist(request.checklist());
        if (request.maxXp() != null) assignment.setMaxXp(request.maxXp());
        if (request.deadline() != null) assignment.setDeadline(request.deadline());
        return AssignmentResponse.detail(assignmentRepository.save(assignment), null, List.of());
    }

    @Transactional
    public void deleteAssignment(Long id) {
        if (!assignmentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Задание не найдено");
        }
        assignmentRepository.deleteById(id);
    }

    // ---- Submissions (admin can view/override any grade) ----

    @Transactional(readOnly = true)
    public List<SubmissionResponse> listSubmissions() {
        return submissionRepository.findAll().stream()
                .map(s -> SubmissionResponse.from(s, List.of())).toList();
    }

    @Transactional
    public SubmissionResponse overrideSubmission(Long id, AdminSubmissionGradeRequest request) {
        Submission submission = submissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Сдача не найдена"));
        if (request.grade() != null) submission.setGrade(request.grade());
        if (request.xpAwarded() != null) submission.setXpAwarded(request.xpAwarded());
        if (request.status() != null) submission.setStatus(SubmissionStatus.valueOf(request.status()));
        if (request.instructorFeedback() != null) submission.setInstructorFeedback(request.instructorFeedback());
        return SubmissionResponse.from(submissionRepository.save(submission), List.of());
    }

    // ---- Quests (admin CRUD) ----

    public record AdminStats(
            long users, long students, long instructors, long admins,
            long courses, long assignments, long submissions,
            long pendingSubmissions, long gradedSubmissions, long totalXpAwarded) {}

    @Transactional(readOnly = true)
    public AdminStats stats() {
        long students = userRepository.countByRole(UserRole.ROLE_STUDENT);
        long instructors = userRepository.countByRole(UserRole.ROLE_INSTRUCTOR);
        long admins = userRepository.countByRole(UserRole.ROLE_ADMIN);
        long pending = submissionRepository.countByStatus(SubmissionStatus.PENDING);
        long graded = submissionRepository.countByStatus(SubmissionStatus.GRADED);
        return new AdminStats(
                userRepository.count(), students, instructors, admins,
                courseRepository.count(), assignmentRepository.count(), submissionRepository.count(),
                pending, graded, submissionRepository.sumXpAwarded());
    }

    @Transactional(readOnly = true)
    public List<Quest> listQuests() {
        return questRepository.findAll();
    }

    @Transactional
    public Quest createQuest(String title, String type, Integer targetCount, Integer rewardXp) {
        return questRepository.save(Quest.builder()
                .title(title).type(type).targetCount(targetCount).rewardXp(rewardXp).build());
    }

    @Transactional
    public Quest updateQuest(Long id, String title, String type, Integer targetCount, Integer rewardXp) {
        Quest quest = questRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Квест не найден"));
        if (title != null) quest.setTitle(title);
        if (type != null) quest.setType(type);
        if (targetCount != null) quest.setTargetCount(targetCount);
        if (rewardXp != null) quest.setRewardXp(rewardXp);
        return questRepository.save(quest);
    }

    @Transactional
    public void deleteQuest(Long id) {
        if (!questRepository.existsById(id)) {
            throw new ResourceNotFoundException("Квест не найден");
        }
        questRepository.deleteById(id);
    }
}