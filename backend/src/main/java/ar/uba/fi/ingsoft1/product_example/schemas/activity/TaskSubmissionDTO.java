package ar.uba.fi.ingsoft1.product_example.schemas.activity;

import ar.uba.fi.ingsoft1.product_example.model.activity.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.AudioEvidenceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.EvidenceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.FileEvidenceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence.ImageEvidenceDTO;
import java.time.LocalDateTime;

public record TaskSubmissionDTO(
        Long id,
        Long activityId,
        String submittedByUsername,
        String comment,
        EvidenceDTO evidence,
        TaskSubmissionStatus status,
        LocalDateTime createdAt,
        LocalDateTime completedAt) {
    public static TaskSubmissionDTO fromEntity(TaskSubmission submission) {
        return new TaskSubmissionDTO(
                submission.getId(),
                submission.getActivity().getId(),
                submission.getSubmittedBy().getUsername(),
                submission.getComment(),
                toDTO(submission.getEvidence()),
                submission.getStatus(),
                submission.getCreatedAt(),
                submission.getCompletedAt());
    }

    private static EvidenceDTO toDTO(ar.uba.fi.ingsoft1.product_example.model.activity.evidence.Evidence evidence) {
        EvidenceType type = evidence.getType();
        return switch (type) {
            case IMAGE -> new ImageEvidenceDTO(evidence.getUrl());
            case AUDIO -> new AudioEvidenceDTO(evidence.getUrl());
            case FILE -> new FileEvidenceDTO(evidence.getUrl());
        };
    }
}
