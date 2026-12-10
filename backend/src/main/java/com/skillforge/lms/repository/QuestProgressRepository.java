package com.skillforge.lms.repository;
import com.skillforge.lms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface QuestProgressRepository extends JpaRepository<QuestProgress, Long> {
    List<QuestProgress> findByStudent(User student);
    Optional<QuestProgress> findByStudentAndQuest(User student, Quest quest);
}
