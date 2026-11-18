package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import jakarta.annotation.Nullable;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@Entity
@EntityListeners(AuditingEntityListener.class)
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
        @JoinColumn(name = "submitted_by_user_id", referencedColumnName = "user_id", nullable = false)
    })
    private GroupMember submitter;

    @OneToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "appealed_submission_id", nullable = true, updatable = false, unique = true)
    private TaskSubmission appealOf;

    @OneToOne(mappedBy = "appealOf")
    private TaskSubmission appealedBy;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TaskSubmissionEvidence> evidences = new ArrayList<>();

    @Column(length = 1000)
    private String comment;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    private Instant completedAt;

    @Column(name = "required_approvals", nullable = false)
    private int frozenRequiredApprovals;

    public Instant getEffectiveCreatedAt() {
        TaskSubmission original = this;
        while (original.appealOf != null) {
            original = original.appealOf;
        }
        return original.createdAt;
    }

    // Relación bidireccional con TaskReview
    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TaskReview> reviews = new ArrayList<>();

    public TaskSubmission(Task task, GroupMember submitter, String comment) {
        this.task = task;
        this.submitter = submitter;
        this.comment = comment;
        this.frozenRequiredApprovals = computeRequiredApprovals();
    }

    public TaskSubmission(Task task, GroupMember submitter, @Nullable String evidenceUrl, String comment) {
        this(task, submitter, comment);
        if (evidenceUrl != null) {
            task.getEvidenceType().ifPresent(type -> addEvidence(type, evidenceUrl));
        }
    }

    public TaskSubmission(TaskSubmission appealOf, String comment) {
        this.task = appealOf.getTask();
        this.submitter = appealOf.getSubmitter();
        this.comment = comment;
        this.appealOf = appealOf;
        appealOf.appealedBy = this; // Bidirectional relationship between the original Submission and its appeal
        appealOf.getEvidences().forEach(evidence -> addEvidence(evidence.getEvidenceType(), evidence.getEvidenceUrl()));
        this.frozenRequiredApprovals = computeRequiredApprovals();
    }

    public TaskSubmission(TaskSubmission appealOf, String evidenceUrl, String comment) {
        this(appealOf, comment);
        if (evidenceUrl != null) {
            task.getEvidenceType().ifPresent(type -> addEvidence(type, evidenceUrl));
        }
    }

    public TaskSubmissionEvidence addEvidence(EvidenceType type, String url) {
        TaskSubmissionEvidence evidence = new TaskSubmissionEvidence(this, type, url);
        evidences.add(evidence);
        return evidence;
    }

    public TaskSubmissionStatus getStatus() {
        for (TaskReview review : reviews)
            if (review.getResult() == TaskReviewResult.REJECTED) return TaskSubmissionStatus.REJECTED;

        if (getTask().getApprovalMethod().meetsConditionsForApproval(this) && hasEnoughApprovals()) {
            return TaskSubmissionStatus.APPROVED;
        }

        if (task.getGroup().isDissolved()) {
            return TaskSubmissionStatus.REJECTED;
        }

        return TaskSubmissionStatus.PENDING;
    }

    private boolean hasEnoughApprovals() {
        return getCurrentApprovals() >= getRequiredApprovals();
    }

    public long getCurrentApprovals() {
        return reviews.stream()
                .filter(review -> review.getResult() == TaskReviewResult.APPROVED)
                .map(review -> review.getReviewer().getUser().getUsername())
                .distinct()
                .count();
    }

    public int getRequiredApprovals() {
        return frozenRequiredApprovals;
    }

    private int computeRequiredApprovals() {
        int requiredByMethod = task.getApprovalMethod().requiredApprovals(this);
        if (!submitter.isUnderReview()) {
            return requiredByMethod;
        }
        return Math.max(requiredByMethod, Math.min(2, getEligibleReviewers().size()));
    }

    public boolean isSubmitterUnderReview() {
        return submitter.isUnderReview();
    }

    public boolean canBeAppealed() {
        return appealedBy == null && appealOf == null && getStatus() == TaskSubmissionStatus.REJECTED;
    }

    public List<GroupMember> getEligibleReviewers() {
        if (task == null || task.getGroup() == null || submitter == null) {
            return List.of();
        }

        List<String> participants = task.getParticipants().stream()
                .map(member -> member.getUser().getUsername())
                .toList();


        List<GroupMember> eligibleReviewers = task.getGroup().getMembers().stream()
                .filter(GroupMember::isActive)
                .filter(member -> member.getRole().canReview())
                .filter(member -> !member.getUser()
                        .getUsername()
                        .equals(submitter.getUser().getUsername()))
                .filter(member -> !participants.contains(member.getUser().username()))
                .toList();

        if (appealOf != null) {
            List<String> rejecters = appealOf.getReviews().stream()
                    .filter(review -> review.getResult().equals(TaskReviewResult.REJECTED))
                    .map(review -> review.getReviewer().getUser().getUsername())
                    .toList();

            List<GroupMember> reviewersExceptRejecters = eligibleReviewers.stream()
                    .filter(member -> !rejecters.contains(member.getUser().getUsername()))
                    .toList();

            if (!reviewersExceptRejecters.isEmpty()) {
                eligibleReviewers = reviewersExceptRejecters;
            }
        }

        return eligibleReviewers;
    }

    public TaskReview addReview(TaskReview review) {
        reviews.add(review);
        review.setSubmission(this);
        return review;
    }
}
