package com.skillforge.lms.repository;

import com.skillforge.lms.entity.StudentGroup;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentGroupRepository extends JpaRepository<StudentGroup, Long> {
    List<StudentGroup> findByInstructor(User instructor);
    java.util.Optional<StudentGroup> findByIdAndInstructor(Long id, User instructor);
}
