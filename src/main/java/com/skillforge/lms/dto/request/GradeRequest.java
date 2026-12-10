package com.skillforge.lms.dto.request;
import com.skillforge.lms.entity.SubmissionStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
public record GradeRequest(
        @NotNull @Min(0) @Max(100) Integer grade,
        @NotNull @Min(0) Integer xpAwarded,
        @NotNull SubmissionStatus status,
        String instructorFeedback) {}
