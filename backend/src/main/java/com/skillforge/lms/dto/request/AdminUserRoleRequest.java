package com.skillforge.lms.dto.request;

import com.skillforge.lms.entity.UserRole;
import jakarta.validation.constraints.NotNull;

public record AdminUserRoleRequest(@NotNull UserRole role) {}