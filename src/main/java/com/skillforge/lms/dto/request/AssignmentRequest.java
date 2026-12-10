package com.skillforge.lms.dto.request;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import java.time.OffsetDateTime;
public record AssignmentRequest(
        @NotNull Long courseId,
        @NotBlank String title,
        String description,
        String checklist,
        @Min(1) Integer maxXp,
        OffsetDateTime deadline) {}
