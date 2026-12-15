package com.skillforge.lms.controller;

import com.skillforge.lms.dto.request.*;
import com.skillforge.lms.dto.response.*;
import com.skillforge.lms.entity.Quest;
import com.skillforge.lms.service.AdminService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@SecurityRequirement(name = "bearerAuth")
public class AdminController {
    private final AdminService adminService;

    // Users
    @GetMapping("/users")
    public List<UserResponse> listUsers() {
        return adminService.listUsers();
    }

    @GetMapping("/users/{id}")
    public UserResponse getUser(@PathVariable Long id) {
        return adminService.getUser(id);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody AdminUserRequest request) {
        return adminService.createUser(request);
    }

    @PutMapping("/users/{id}/role")
    public UserResponse changeUserRole(@PathVariable Long id, @Valid @RequestBody AdminUserRoleRequest request) {
        return adminService.changeUserRole(id, request);
    }

    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
    }

    // Courses
    @GetMapping("/courses")
    public List<CourseResponse> listCourses() {
        return adminService.listCourses();
    }

    @PutMapping("/courses/{id}")
    public CourseResponse updateCourse(@PathVariable Long id, @Valid @RequestBody com.skillforge.lms.dto.request.AdminCourseUpdate request) {
        return adminService.updateCourse(id, request);
    }

    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCourse(@PathVariable Long id) {
        adminService.deleteCourse(id);
    }

    // Assignments
    @GetMapping("/assignments")
    public List<AssignmentResponse> listAssignments() {
        return adminService.listAssignments();
    }

    @PutMapping("/assignments/{id}")
    public AssignmentResponse updateAssignment(@PathVariable Long id, @Valid @RequestBody AdminAssignmentUpdate request) {
        return adminService.updateAssignment(id, request);
    }

    @DeleteMapping("/assignments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAssignment(@PathVariable Long id) {
        adminService.deleteAssignment(id);
    }

    // Submissions
    @GetMapping("/submissions")
    public List<SubmissionResponse> listSubmissions() {
        return adminService.listSubmissions();
    }

    @PutMapping("/submissions/{id}/grade")
    public SubmissionResponse overrideSubmission(@PathVariable Long id,
                                                  @Valid @RequestBody AdminSubmissionGradeRequest request) {
        return adminService.overrideSubmission(id, request);
    }

    // Quests
    @GetMapping("/quests")
    public List<Quest> listQuests() {
        return adminService.listQuests();
    }

    @GetMapping("/stats")
    public AdminService.AdminStats stats() {
        return adminService.stats();
    }

    @PostMapping("/quests")
    @ResponseStatus(HttpStatus.CREATED)
    public Quest createQuest(@RequestParam String title, @RequestParam String type,
                             @RequestParam Integer targetCount, @RequestParam Integer rewardXp) {
        return adminService.createQuest(title, type, targetCount, rewardXp);
    }

    @PutMapping("/quests/{id}")
    public Quest updateQuest(@PathVariable Long id, @RequestParam(required = false) String title,
                             @RequestParam(required = false) String type,
                             @RequestParam(required = false) Integer targetCount,
                             @RequestParam(required = false) Integer rewardXp) {
        return adminService.updateQuest(id, title, type, targetCount, rewardXp);
    }

    @DeleteMapping("/quests/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteQuest(@PathVariable Long id) {
        adminService.deleteQuest(id);
    }
}