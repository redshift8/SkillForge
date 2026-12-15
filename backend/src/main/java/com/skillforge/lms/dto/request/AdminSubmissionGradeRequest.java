package com.skillforge.lms.dto.request;

import jakarta.validation.constraints.Min;

public record AdminSubmissionGradeRequest(
        @Min(0) Integer grade,
        @Min(0) Integer xpAwarded,
        String status,
        String instructorFeedback) {}