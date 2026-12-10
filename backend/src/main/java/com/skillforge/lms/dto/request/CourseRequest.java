package com.skillforge.lms.dto.request;
import jakarta.validation.constraints.NotBlank;
public record CourseRequest(@NotBlank String code, @NotBlank String title, String description, String semester) {}
