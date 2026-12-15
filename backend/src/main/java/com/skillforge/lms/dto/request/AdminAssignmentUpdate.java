package com.skillforge.lms.dto.request;

import java.time.OffsetDateTime;

public record AdminAssignmentUpdate(
        String title,
        String description,
        String checklist,
        Integer maxXp,
        OffsetDateTime deadline) {}