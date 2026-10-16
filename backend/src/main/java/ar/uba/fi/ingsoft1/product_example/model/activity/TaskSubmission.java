package ar.uba.fi.ingsoft1.product_example.model.activity;

import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.Evidence;
import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceFactory;
import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "task_submissions")
@NoArgsConstructor
public class TaskSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relación bidireccional con Activity
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User submittedBy;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false)
    private EvidenceType evidenceType;

    @Column(name = "evidence_url", nullable = false)
    private String evidenceUrl;

    @Column(length = 1000)
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskSubmissionStatus status = TaskSubmissionStatus.PENDING;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime completedAt;

    // Relación bidireccional con TaskReview
    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TaskReview> reviews = new ArrayList<>();

    public TaskSubmission(
            Activity activity, User submittedBy, EvidenceType evidenceType, String evidenceUrl, String comment) {
        this.activity = activity;
        this.submittedBy = submittedBy;
        this.evidenceType = evidenceType;
        this.evidenceUrl = evidenceUrl;
        this.comment = comment;
    }

    public Evidence getEvidence() {
        return EvidenceFactory.create(evidenceType, evidenceUrl);
    }

    public void addReview(TaskReview review) {
        reviews.add(review);
        review.setSubmission(this);
    }
}
