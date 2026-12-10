package com.skillforge.lms.repository;
import com.skillforge.lms.entity.StudentProfile;
import com.skillforge.lms.entity.StudentGroup;
import com.skillforge.lms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
    Optional<StudentProfile> findByUser(User user);
    List<StudentProfile> findByStudentGroup(StudentGroup studentGroup);
}
