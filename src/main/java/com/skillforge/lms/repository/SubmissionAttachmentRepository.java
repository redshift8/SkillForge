package com.skillforge.lms.repository;
import com.skillforge.lms.entity.Submission;
import com.skillforge.lms.entity.SubmissionAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SubmissionAttachmentRepository extends JpaRepository<SubmissionAttachment, Long> { List<SubmissionAttachment> findBySubmission(Submission submission); }
