package com.skillforge.lms.dto.response;

import org.springframework.lang.NonNull;

public record AuthResponse(
        @NonNull String token,
        String refreshToken,
        @NonNull UserResponse user
) {
    public AuthResponse(@NonNull String token, @NonNull UserResponse user) {
        this(token, null, user);
    }
}
