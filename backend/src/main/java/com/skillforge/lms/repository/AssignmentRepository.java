package com.skillforge.lms.repository;

import com.skillforge.lms.entity.Assignment;
import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    Page<Assignment> findByCourse(Course course, Pageable pageable);

    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.course WHERE a.course = :course")
    Page<Assignment> findByCourseWithCourse(@org.springframework.data.repository.query.Param("course") Course course, Pageable pageable);

    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.course WHERE a.course.instructor = :instructor")
    List<Assignment> findByInstructorWithCourse(@org.springframework.data.repository.query.Param("instructor") User instructor);
}
