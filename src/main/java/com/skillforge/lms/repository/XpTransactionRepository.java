package com.skillforge.lms.repository;
import com.skillforge.lms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface XpTransactionRepository extends JpaRepository<XpTransaction, Long> {
    List<XpTransaction> findByStudentOrderByCreatedAtDesc(User student);
    Optional<XpTransaction> findByStudentAndSourceTypeAndSourceId(User student, String sourceType, Long sourceId);
    Optional<XpTransaction> findByStudentAndAssignment(User student, Assignment assignment);
}
