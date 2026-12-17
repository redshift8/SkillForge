package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.UserResponse;
import com.skillforge.lms.service.CourseEnrollmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/courses/{courseId}/students")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class CourseEnrollmentController {
    private final CourseEnrollmentService enrollmentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public List<UserResponse> students(@PathVariable Long courseId) {
        return enrollmentService.listStudents(courseId);
    }

    @GetMapping("/search")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public List<UserResponse> search(@PathVariable Long courseId, @RequestParam(required = false) String q) {
        return enrollmentService.searchStudents(q);
    }

    @PutMapping("/{studentId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void enroll(@PathVariable Long courseId, @PathVariable Long studentId) {
        enrollmentService.enroll(courseId, studentId);
    }

    @DeleteMapping("/{studentId}")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unenroll(@PathVariable Long courseId, @PathVariable Long studentId) {
        enrollmentService.unenroll(courseId, studentId);
    }
}
