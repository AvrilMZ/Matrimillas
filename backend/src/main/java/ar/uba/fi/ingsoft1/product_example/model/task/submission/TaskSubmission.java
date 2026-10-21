package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "task_submissions")
@NoArgsConstructor
public class TaskSubmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false, updatable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "group_id", referencedColumnName = "group_id", nullable = false),
        @JoinColumn(name = "submitted_by", referencedColumnName = "username", nullable = false)
    })
    private GroupMember submittedBy;

    @OneToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "appealed_submission_id", nullable = true, updatable = false, unique = true)
    private TaskSubmission appealOf;

    @Enumerated(EnumType.STRING)
    @Column(name = "evidence_type", nullable = false)
    private EvidenceType evidenceType;

    @Column(name = "evidence_url", nullable = false)
    private String evidenceUrl;

    @Column(length = 1000)
    private String comment;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime completedAt;

    // Relación bidireccional con TaskReview
    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TaskReview> reviews = new ArrayList<>();

    public TaskSubmission(
            Task task, GroupMember submittedBy, EvidenceType evidenceType, String evidenceUrl, String comment) {
        this.task = task;
        this.submittedBy = submittedBy;
        this.evidenceType = evidenceType;
        this.evidenceUrl = evidenceUrl;
        this.comment = comment;
    }

    public TaskSubmission(TaskSubmission appealOf, EvidenceType evidenceType, String evidenceUrl, String comment) {
        this(appealOf.getTask(), appealOf.getSubmittedBy(), evidenceType, evidenceUrl, comment);
        this.appealOf = appealOf;
    }

    public TaskSubmissionStatus getStatus() {
        for (TaskReview review : reviews)
            if (review.getResult() == TaskReviewResult.REJECTED) return TaskSubmissionStatus.REJECTED;

        if (getTask().getApprovalMethod().meetsConditionsForApproval(this)) return TaskSubmissionStatus.APPROVED;

        return TaskSubmissionStatus.PENDING;
    }

    public List<GroupMember> getEligibleReviewers() {
        return task.getGroup().getMembers().stream()
                .filter(member -> member.getRole().canReview())
                .filter(member -> !member.getUsername().equals(submittedBy.getUsername()))
                .toList();
    }
}
