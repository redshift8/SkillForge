package com.skillforge.lms.repository;

import com.skillforge.lms.entity.Assignment;
import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    Page<Assignment> findByCourse(Course course, Pageable pageable);

    /** Блокирует строку задания до конца транзакции: сериализует параллельные сдачи. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Assignment a WHERE a.id = :id")
    Optional<Assignment> findByIdForUpdate(@org.springframework.data.repository.query.Param("id") Long id);

    Page<Assignment> findByCourseIn(Collection<Course> courses, Pageable pageable);

    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.course WHERE a.course = :course")
    Page<Assignment> findByCourseWithCourse(@org.springframework.data.repository.query.Param("course") Course course, Pageable pageable);

    @Query("SELECT a FROM Assignment a LEFT JOIN FETCH a.course WHERE a.course.instructor = :instructor")
    List<Assignment> findByInstructorWithCourse(@org.springframework.data.repository.query.Param("instructor") User instructor);
}
