package com.skillforge.lms.repository;
import com.skillforge.lms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface StudentBadgeRepository extends JpaRepository<StudentBadge, Long> {
    List<StudentBadge> findByStudent(User student);
    boolean existsByStudentAndBadge(User student, Badge badge);
}
