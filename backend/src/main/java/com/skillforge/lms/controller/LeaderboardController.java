package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.LeaderboardEntryResponse;
import com.skillforge.lms.exception.BadRequestException;
import com.skillforge.lms.service.LeaderboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LeaderboardController {
    private final LeaderboardService leaderboardService;

    @GetMapping
    public Page<LeaderboardEntryResponse> leaderboard(
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false, defaultValue = "xp") String sortBy,
            @PageableDefault(size = 50) Pageable pageable) {
        Long parsedGroupId = groupId == null || groupId.isBlank() ? null : parseGroupId(groupId);
        return leaderboardService.leaderboard(parsedGroupId, sortBy, pageable);
    }

    private Long parseGroupId(String groupId) {
        try {
            return Long.parseLong(groupId);
        } catch (NumberFormatException e) {
            throw new BadRequestException("groupId должен быть числом");
        }
    }
}
