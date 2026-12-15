package com.skillforge.lms.dto.response;
import com.skillforge.lms.entity.Submission;
import com.skillforge.lms.entity.SubmissionStatus;
import java.time.OffsetDateTime;
import java.util.List;
public record SubmissionResponse(Long id, Long assignmentId, String studentName, String studentComment,
                                 Integer grade, Integer xpAwarded, SubmissionStatus status,
                                 Integer attemptNumber, Boolean isLatest, String instructorFeedback,
                                 OffsetDateTime submittedAt, List<AttachmentResponse> attachments,
                                 String code, Integer judgePassed, Integer judgeTotal,
                                 List<JudgeResultResponse.TestResult> judgeResults) {
    public record AttachmentResponse(String artifactType, String url) {}
    public static SubmissionResponse from(Submission submission, List<AttachmentResponse> attachments) {
        return from(submission, attachments, null);
    }
    public static SubmissionResponse from(Submission submission, List<AttachmentResponse> attachments,
                                          JudgeResultResponse judge) {
        return new SubmissionResponse(submission.getId(), submission.getAssignment().getId(),
                submission.getStudent().getFirstName() + " " + submission.getStudent().getLastName(),
                submission.getStudentComment(), submission.getGrade(), submission.getXpAwarded(),
                submission.getStatus(), submission.getAttemptNumber(), submission.getIsLatest(),
                submission.getInstructorFeedback(), submission.getSubmittedAt(), attachments,
                submission.getCode(),
                judge == null ? null : judge.passed(),
                judge == null ? null : judge.total(),
                judge == null ? null : judge.results());
    }
}
