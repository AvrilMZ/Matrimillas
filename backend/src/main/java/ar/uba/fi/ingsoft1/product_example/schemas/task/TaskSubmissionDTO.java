package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import java.time.Instant;
import java.util.List;

public record TaskSubmissionDTO(
        Long id,
        Long taskId,
        String submittedByUsername,
        String comment,
        List<TaskSubmissionEvidenceDTO> evidences,
        TaskSubmissionStatus status,
        Instant createdAt,
        Instant completedAt,
        Long appealOfId,
        boolean canBeAppealed,
        boolean submitterUnderReview,
        int approvalsDone,
        int approvalsNeeded) {
    public static TaskSubmissionDTO fromEntity(TaskSubmission submission) {
        return new TaskSubmissionDTO(
                submission.getId(),
                submission.getTask().getId(),
                submission.getSubmitter().getUser().getUsername(),
                submission.getComment(),
                submission.getEvidences().stream()
                        .map(TaskSubmissionEvidenceDTO::fromEntity)
                        .toList(),
                submission.getStatus(),
                submission.getCreatedAt(),
                submission.getCompletedAt(),
                submission.getAppealOf() == null
                        ? null
                        : submission.getAppealOf().getId(),
                submission.canBeAppealed(),
                submission.isSubmitterUnderReview(),
                (int) submission.getCurrentApprovals(),
                submission.getRequiredApprovals());
    }
}
