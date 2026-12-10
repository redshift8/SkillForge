package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.ProfileResponse;
import com.skillforge.lms.service.ProfileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/profile")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class ProfileController {
    private final ProfileService profileService;

    @GetMapping("/me")
    @PreAuthorize("hasRole('STUDENT')")
    public ProfileResponse profile() {
        return profileService.getProfile();
    }
}
