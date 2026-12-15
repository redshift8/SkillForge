package com.skillforge.lms.dto.request;

public record AdminCourseUpdate(
        String code,
        String title,
        String description,
        String semester) {}