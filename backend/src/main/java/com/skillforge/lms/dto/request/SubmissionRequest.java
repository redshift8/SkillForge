package com.skillforge.lms.dto.request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
public record SubmissionRequest(
        @NotNull Long assignmentId,
        @Size(max = 10_000) String studentComment,
        @Size(max = 100_000) String code,
        @Size(max = 10) @Valid List<AttachmentRequest> attachments) {
    public record AttachmentRequest(@NotBlank @Size(max = 100) String artifactType,
                                    @NotBlank @Size(max = 2000) String url) {}
}
