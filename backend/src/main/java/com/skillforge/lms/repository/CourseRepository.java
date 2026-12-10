package com.skillforge.lms.repository;
import com.skillforge.lms.entity.Course;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByInstructor(User instructor);
}
