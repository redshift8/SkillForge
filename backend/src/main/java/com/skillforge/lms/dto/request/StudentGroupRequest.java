package com.skillforge.lms.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StudentGroupRequest(@NotBlank @Size(max = 100) String name) {}
