package com.skillforge.lms.dto.request;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;
public record SubmissionRequest(
        @NotNull Long assignmentId,
        @NotBlank(message = "Ссылка на GitHub-репозиторий не может быть пустой") String studentComment,
        @Valid List<AttachmentRequest> attachments) {
    public record AttachmentRequest(@NotBlank String artifactType, @NotBlank String url) {}
}
