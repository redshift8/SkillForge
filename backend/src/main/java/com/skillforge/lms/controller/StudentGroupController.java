package com.skillforge.lms.controller;

import com.skillforge.lms.dto.request.StudentGroupRequest;
import com.skillforge.lms.dto.response.StudentGroupResponse;
import com.skillforge.lms.service.StudentGroupService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class StudentGroupController {
    private final StudentGroupService groupService;

    @GetMapping
    public List<StudentGroupResponse> list() {
        return groupService.list();
    }

    @GetMapping("/{groupId}")
    public StudentGroupResponse get(@PathVariable Long groupId) {
        return groupService.get(Objects.requireNonNull(groupId, "groupId"));
    }

    @PostMapping
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentGroupResponse create(@Valid @RequestBody StudentGroupRequest request) {
        return groupService.create(request);
    }

    @PutMapping("/{groupId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public StudentGroupResponse update(@PathVariable Long groupId,
                                       @Valid @RequestBody StudentGroupRequest request) {
        return groupService.update(Objects.requireNonNull(groupId, "groupId"), request);
    }

    @DeleteMapping("/{groupId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long groupId) {
        groupService.delete(Objects.requireNonNull(groupId, "groupId"));
    }

    @PutMapping("/{groupId}/students/{studentId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public Map<String, String> addStudent(@PathVariable Long groupId, @PathVariable Long studentId) {
        groupService.addStudent(Objects.requireNonNull(groupId, "groupId"),
                Objects.requireNonNull(studentId, "studentId"));
        return Map.of("status", "OK");
    }

    @DeleteMapping("/{groupId}/students/{studentId}")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStudent(@PathVariable Long groupId, @PathVariable Long studentId) {
        groupService.removeStudent(Objects.requireNonNull(groupId, "groupId"),
                Objects.requireNonNull(studentId, "studentId"));
    }
}
