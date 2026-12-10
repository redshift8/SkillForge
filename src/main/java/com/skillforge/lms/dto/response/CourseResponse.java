package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.Course;
public record CourseResponse(Long id, String code, String title, String description, String semester) {
    public static CourseResponse from(Course course) {
        return new CourseResponse(course.getId(), course.getCode(), course.getTitle(), course.getDescription(), course.getSemester());
    }
}
