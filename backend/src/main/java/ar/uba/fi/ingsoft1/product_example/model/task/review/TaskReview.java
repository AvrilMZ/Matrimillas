package ar.uba.fi.ingsoft1.product_example.model.task.review;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(
        name = "task_reviews",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_submission_reviewer",
                        columnNames = {"submission_id", "reviewer_member_id"}))
@NoArgsConstructor
public class TaskReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Relación bidireccional con TaskSubmission
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submission_id", nullable = false)
    private TaskSubmission submission;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reviewer_member_id", nullable = false)
    private GroupMember reviewer;

    // TODO for implementation of revision requests
    //    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    //    @JoinColumns(...)
    //    private SubmissionParticipant revisionRequestedBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TaskReviewResult result;

    private String comment;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public TaskReview(TaskSubmission submission, GroupMember reviewer, TaskReviewResult result, String comment) {
        this.submission = submission;
        this.reviewer = reviewer;
        this.result = result;
        this.comment = comment;
    }
}
