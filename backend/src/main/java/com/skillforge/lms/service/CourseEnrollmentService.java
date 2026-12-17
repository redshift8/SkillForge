package com.skillforge.lms.service;

import com.skillforge.lms.dto.response.UserResponse;
import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.CourseEnrollment;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.CourseEnrollmentRepository;
import com.skillforge.lms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Запись студентов на курс. Управляет владелец курса (инструктор) или администратор. */
@Service
@RequiredArgsConstructor
public class CourseEnrollmentService {
    private final CourseEnrollmentRepository enrollmentRepository;
    private final CourseService courseService;
    private final UserRepository userRepository;
    private final AuthService authService;

    @Transactional(readOnly = true)
    public List<UserResponse> listStudents(Long courseId) {
        Course course = courseService.getById(courseId);
        assertCanManage(course);
        return enrollmentRepository.findStudentsByCourse(course).stream().map(UserResponse::from).toList();
    }

    /** Поиск студентов для записи на курс. Короче двух символов — пустой результат (не даём выгружать всех). */
    @Transactional(readOnly = true)
    public List<UserResponse> searchStudents(String query) {
        authService.getCurrentUser();
        String q = query == null ? "" : query.trim();
        if (q.length() < 2) {
            return List.of();
        }
        return userRepository.searchByRole(UserRole.ROLE_STUDENT, q, PageRequest.of(0, 20))
                .stream().map(UserResponse::from).toList();
    }

    @Transactional
    public void enroll(Long courseId, Long studentId) {
        Course course = courseService.getById(courseId);
        assertCanManage(course);
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        if (student.getRole() != UserRole.ROLE_STUDENT) {
            throw new BadRequestException("На курс можно записать только студента");
        }
        if (enrollmentRepository.existsByCourseAndStudent(course, student)) {
            return; // идемпотентно
        }
        enrollmentRepository.save(CourseEnrollment.builder().course(course).student(student).build());
    }

    @Transactional
    public void unenroll(Long courseId, Long studentId) {
        Course course = courseService.getById(courseId);
        assertCanManage(course);
        User student = userRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Пользователь не найден"));
        enrollmentRepository.findByCourseAndStudent(course, student).ifPresent(enrollmentRepository::delete);
    }

    private void assertCanManage(Course course) {
        User user = authService.getCurrentUser();
        boolean isAdmin = user.getRole() == UserRole.ROLE_ADMIN;
        boolean isOwner = course.getInstructor() != null && course.getInstructor().getId().equals(user.getId());
        if (!isAdmin && !isOwner) {
            throw new AccessDeniedException("Управлять записью может только инструктор курса или администратор");
        }
    }
}
