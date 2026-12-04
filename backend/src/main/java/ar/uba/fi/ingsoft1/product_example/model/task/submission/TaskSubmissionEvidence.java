package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "task_submission_evidences")
@NoArgsConstructor
public class TaskSubmissionEvidence {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false, updatable = false)
    private TaskSubmission submission;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false)
    private EvidenceType evidenceType;

    @Column(name = "evidence_url", nullable = false)
    private String evidenceUrl;

    public TaskSubmissionEvidence(TaskSubmission submission, EvidenceType evidenceType, String evidenceUrl) {
        this.submission = submission;
        this.evidenceType = evidenceType;
        this.evidenceUrl = evidenceUrl;
    }
}
