package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.LeaderboardEntryResponse;
import com.skillforge.lms.service.LeaderboardService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/leaderboard")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class LeaderboardController {
    private final LeaderboardService leaderboardService;

    @GetMapping
    public List<LeaderboardEntryResponse> leaderboard(@RequestParam(required = false) Long groupId,
                                                       @RequestParam(required = false, defaultValue = "xp") String sortBy) {
        return leaderboardService.leaderboard(groupId, sortBy);
    }
}
