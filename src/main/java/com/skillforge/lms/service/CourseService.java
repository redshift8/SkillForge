package com.skillforge.lms.service;

import com.skillforge.lms.dto.request.CourseRequest;
import com.skillforge.lms.dto.response.CourseResponse;
import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.User;
import com.skillforge.lms.entity.UserRole;
import com.skillforge.lms.exception.ResourceNotFoundException;
import com.skillforge.lms.repository.CourseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {
    private final CourseRepository courseRepository;
    private final AuthService authService;

    public List<CourseResponse> list() {
        User user = authService.getCurrentUser();
        List<Course> courses = user.getRole() == UserRole.ROLE_INSTRUCTOR
                ? courseRepository.findByInstructor(user) : courseRepository.findAll();
        return courses.stream().map(CourseResponse::from).toList();
    }

    @Transactional
    public CourseResponse create(CourseRequest request) {
        User instructor = authService.getCurrentUser();
        if (instructor.getRole() != UserRole.ROLE_INSTRUCTOR) {
            throw new org.springframework.security.access.AccessDeniedException("Instructor role required");
        }
        Course course = Course.builder()
                .code(request.code()).title(request.title())
                .description(request.description()).semester(request.semester())
                .instructor(instructor).build();
        return CourseResponse.from(courseRepository.save(java.util.Objects.requireNonNull(course)));
    }

    public Course getById(@NonNull Long id) {
        return courseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Курс не найден"));
    }
}
