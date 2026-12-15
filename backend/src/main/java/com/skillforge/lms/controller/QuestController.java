package com.skillforge.lms.controller;

import com.skillforge.lms.dto.response.QuestProgressResponse;
import com.skillforge.lms.service.QuestEngineService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/quests")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
public class QuestController {
    private final QuestEngineService questEngineService;

    @GetMapping
    @PreAuthorize("hasRole('STUDENT')")
    public Page<QuestProgressResponse> quests(@PageableDefault(size = 20) Pageable pageable) {
        return questEngineService.list(pageable);
    }
}
