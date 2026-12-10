package com.skillforge.lms.repository;
import com.skillforge.lms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    List<Submission> findByStatusOrderBySubmittedAtAsc(SubmissionStatus status);
    List<Submission> findByStatusAndAssignment_Course_InstructorOrderBySubmittedAtAsc(
            SubmissionStatus status, User instructor);
    long countByStatusAndAssignment_Course_Instructor(SubmissionStatus status, User instructor);
    List<Submission> findByAssignmentAndStudentOrderByAttemptNumberDesc(Assignment assignment, User student);
    Optional<Submission> findTopByAssignmentAndStudentOrderByAttemptNumberDesc(Assignment assignment, User student);
}
