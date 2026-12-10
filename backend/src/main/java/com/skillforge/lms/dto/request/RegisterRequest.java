package com.skillforge.lms.dto.request;
import com.skillforge.lms.entity.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;

public record RegisterRequest(
        @Email @NotBlank String email,
        @NotBlank String password,
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotNull UserRole role,
        @Schema(description = "Required only when registering as an instructor")
        String instructorInviteCode) {}
