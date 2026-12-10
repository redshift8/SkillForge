package com.skillforge.lms.repository;
import com.skillforge.lms.entity.Assignment;
import com.skillforge.lms.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface AssignmentRepository extends JpaRepository<Assignment, Long> { List<Assignment> findByCourse(Course course); }
