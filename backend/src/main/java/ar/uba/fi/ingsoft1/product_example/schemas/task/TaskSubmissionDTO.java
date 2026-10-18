package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import java.time.LocalDateTime;

public record TaskSubmissionDTO(
        Long id,
        Long taskId,
        String submittedByUsername,
        String comment,
        TaskEvidenceDTO evidence,
        TaskSubmissionStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {
    public static TaskSubmissionDTO fromEntity(TaskSubmission submission) {
        return new TaskSubmissionDTO(
                submission.getId(),
                submission.getTask().getId(),
                submission.getSubmitter().getUser().getUsername(),
                submission.getComment(),
                new TaskEvidenceDTO(submission.getEvidenceType(), submission.getEvidenceUrl()),
                submission.getStatus(),
                submission.getCreatedAt(),
                submission.getCompletedAt());
    }
}
