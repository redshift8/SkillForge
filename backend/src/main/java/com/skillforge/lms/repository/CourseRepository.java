package com.skillforge.lms.repository;

import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseRepository extends JpaRepository<Course, Long> {
    Page<Course> findByInstructor(User instructor, Pageable pageable);
}
