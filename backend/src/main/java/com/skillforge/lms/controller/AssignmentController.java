package com.skillforge.lms.controller;

import com.skillforge.lms.dto.request.AssignmentRequest;
import com.skillforge.lms.dto.request.JudgeConfigRequest;
import com.skillforge.lms.dto.response.AssignmentResponse;
import com.skillforge.lms.entity.SubmissionStatus;
import com.skillforge.lms.service.AssignmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequestMapping("/api/assignments")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class AssignmentController {
    private final AssignmentService assignmentService;

    @GetMapping
    public Page<AssignmentResponse> list(@RequestParam(required = false) Long courseId,
                                         @RequestParam(required = false) SubmissionStatus status,
                                         @PageableDefault(size = 20) Pageable pageable) {
        return assignmentService.list(courseId, status, pageable);
    }

    @GetMapping("/{id}")
    public AssignmentResponse detail(@PathVariable Long id) {
        return assignmentService.detail(Objects.requireNonNull(id, "id"));
    }

    @PostMapping
    @PreAuthorize("hasRole('INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse create(@Valid @RequestBody AssignmentRequest request) {
        return assignmentService.create(request);
    }

    /** Настройка автопроверки: стартовый код + тест-кейсы (полная замена). */
    @PutMapping("/{id}/tests")
    @PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")
    public AssignmentResponse updateJudgeConfig(@PathVariable Long id,
                                                @Valid @RequestBody JudgeConfigRequest request) {
        return assignmentService.updateJudgeConfig(id, request);
    }
}
