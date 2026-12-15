package com.skillforge.lms.repository;

import com.skillforge.lms.entity.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByStatusOrderBySubmittedAtAsc(SubmissionStatus status);
    Page<Submission> findByStatusAndAssignment_Course_InstructorOrderBySubmittedAtAsc(
            SubmissionStatus status, User instructor, Pageable pageable);
    long countByStatusAndAssignment_Course_Instructor(SubmissionStatus status, User instructor);
    long countByStatus(SubmissionStatus status);
    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(SUM(s.xpAwarded), 0) FROM Submission s")
    long sumXpAwarded();
    List<Submission> findByAssignmentAndStudentOrderByAttemptNumberDesc(Assignment assignment, User student);
    Optional<Submission> findTopByAssignmentAndStudentOrderByAttemptNumberDesc(Assignment assignment, User student);
}
