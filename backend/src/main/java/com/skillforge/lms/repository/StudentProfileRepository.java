package com.skillforge.lms.repository;

import com.skillforge.lms.entity.StudentProfile;
import com.skillforge.lms.entity.StudentGroup;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUser(User user);
    List<StudentProfile> findByStudentGroup(StudentGroup studentGroup);

    @Modifying
    @Transactional
    @Query("UPDATE StudentProfile p SET p.currentXp = p.currentXp + :diff WHERE p.user.id = :studentId")
    int addXp(@org.springframework.data.repository.query.Param("studentId") Long studentId, @org.springframework.data.repository.query.Param("diff") int diff);
}
