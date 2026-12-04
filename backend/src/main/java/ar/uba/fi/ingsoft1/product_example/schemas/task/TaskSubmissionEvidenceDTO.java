package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionEvidence;

public record TaskSubmissionEvidenceDTO(Long id, EvidenceType evidenceType, String evidenceUrl) {
    public static TaskSubmissionEvidenceDTO fromEntity(TaskSubmissionEvidence evidence) {
        return new TaskSubmissionEvidenceDTO(evidence.getId(), evidence.getEvidenceType(), evidence.getEvidenceUrl());
    }
}
