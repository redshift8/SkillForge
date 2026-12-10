package com.skillforge.lms.dto.response;

import com.skillforge.lms.entity.StudentGroup;

public record StudentGroupResponse(Long id, String name) {
    public static StudentGroupResponse from(StudentGroup group) {
        return new StudentGroupResponse(group.getId(), group.getName());
    }
}
