package com.skillforge.lms.repository;

import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.CourseEnrollment;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CourseEnrollmentRepository extends JpaRepository<CourseEnrollment, Long> {
    boolean existsByCourseAndStudent(Course course, User student);

    Optional<CourseEnrollment> findByCourseAndStudent(Course course, User student);

    @Query("SELECT e.student FROM CourseEnrollment e WHERE e.course = :course ORDER BY e.student.lastName, e.student.firstName")
    List<User> findStudentsByCourse(@Param("course") Course course);

    @Query("SELECT e.course FROM CourseEnrollment e WHERE e.student = :student")
    List<Course> findCoursesByStudent(@Param("student") User student);
}
