package com.skillforge.lms.controller;

import com.skillforge.lms.dto.request.GradeRequest;
import com.skillforge.lms.dto.request.SubmissionRequest;
import com.skillforge.lms.dto.response.SubmissionResponse;
import com.skillforge.lms.service.SubmissionService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/submissions")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class SubmissionController {
    private final SubmissionService submissionService;

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    @ResponseStatus(HttpStatus.CREATED)
    public SubmissionResponse submit(@Valid @RequestBody SubmissionRequest request) {
        return submissionService.submit(request);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public Page<SubmissionResponse> pending(@RequestParam(required = false) Long courseId,
                                             @PageableDefault(size = 20) Pageable pageable) {
        return submissionService.pending(courseId, pageable);
    }

    @PutMapping("/{id}/grade")
    @PreAuthorize("hasRole('INSTRUCTOR')")
    public SubmissionResponse grade(@PathVariable Long id, @Valid @RequestBody GradeRequest request) {
        return submissionService.grade(id, request);
    }
}
