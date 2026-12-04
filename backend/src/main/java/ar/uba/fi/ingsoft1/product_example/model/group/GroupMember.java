package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "group_members",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_group_user",
                        columnNames = {"group_id", "user_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupMember {

    private static final Duration CONSECUTIVE_REJECTION_WINDOW = Duration.ofDays(5);
    private static final int APPROVALS_TO_EXIT_REVIEW = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupRole role;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private double balance = 0;

    @OneToMany(mappedBy = "creator", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    @OneToMany(mappedBy = "submitter", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<TaskSubmission> submissions = new ArrayList<>();

    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<PointMovement> pointMovements = new ArrayList<>();

    private Instant underReviewSince;

    @Enumerated(EnumType.STRING)
    @Column(name = "last_debt_alert_level", nullable = false)
    private DebtAlertLevel lastDebtAlertLevel = DebtAlertLevel.NONE;

    @Column(name = "last_debt_alert_sent_at")
    private Instant lastDebtAlertSentAt;

    public List<PointMovement> getPointMovements() {
        return Collections.unmodifiableList(pointMovements);
    }

    public GroupMember(Group group, User user, GroupRole role) {
        this.group = group;
        this.user = user;
        this.role = role;
    }

    public boolean isAdmin() {
        return role == GroupRole.ADMIN;
    }

    public boolean canReview() {
        return role.canReview();
    }

    public boolean canManageGroup() {
        return role.canManageGroup();
    }

    public void changeRole(GroupRole newRole) {
        this.role = newRole;
    }

    public void leave() {
        this.active = false;
    }

    public void reactivate(GroupRole role) {
        this.active = true;
        this.role = role;
    }

    public void credit(double amount) {
        this.balance += amount;
    }

    public void losePoints(double amount) {
        this.balance -= amount;
    }

    public void debit(double amount, int debtLimit) throws DebtLimitExceededException {
        double result = this.balance - amount;
        if (result < -debtLimit) {
            throw new DebtLimitExceededException(-debtLimit - result);
        }
        this.balance = result;
    }

    public PointMovement addPointMovement(
            PointMovementType type, String reason, String description, double amount, Duration validity) {
        PointMovement pointMovement =
                new PointMovement(this, type, reason, description, amount, LocalDateTime.now(), validity);
        pointMovements.add(pointMovement);
        return pointMovement;
    }

    public boolean isUnderReview() {
        return underReviewSince != null;
    }

    public void markUnderReview(Instant at) {
        this.underReviewSince = at;
    }

    public void clearUnderReview() {
        this.underReviewSince = null;
    }

    public boolean shouldSendDebtAlert(DebtAlertLevel current) {
        return current.isMoreSevereThan(lastDebtAlertLevel);
    }

    public void observeDebtAlert(DebtAlertLevel current) {
        if (current == DebtAlertLevel.NONE) {
            lastDebtAlertLevel = DebtAlertLevel.NONE;
            lastDebtAlertSentAt = null;
            return;
        }
        if (current.isLessSevereThan(lastDebtAlertLevel)) {
            lastDebtAlertLevel = current;
        }
    }

    public void markDebtAlertSent(DebtAlertLevel level, Instant at) {
        this.lastDebtAlertLevel = level;
        this.lastDebtAlertSentAt = at;
    }

    public int consecutiveRejections(Instant now) {
        Instant windowStart = now.minus(CONSECUTIVE_REJECTION_WINDOW);

        int consecutive = 0;
        for (TaskSubmission delivery : resolvedDeliveriesNewestFirst()) {
            if (delivery.getCreatedAt().isBefore(windowStart)) {
                break;
            }
            TaskSubmissionStatus outcome = effectiveOutcome(delivery);
            if (outcome == TaskSubmissionStatus.APPROVED) {
                break;
            }
            if (outcome == TaskSubmissionStatus.REJECTED) {
                consecutive++;
            }
        }
        return consecutive;
    }

    public int consecutiveApprovalsSinceUnderReview() {
        if (!isUnderReview()) {
            return 0;
        }
        int consecutive = 0;
        for (TaskSubmission delivery : resolvedDeliveriesNewestFirst()) {
            if (delivery.getCreatedAt().isBefore(underReviewSince)) {
                break;
            }
            TaskSubmissionStatus outcome = effectiveOutcome(delivery);
            if (outcome == TaskSubmissionStatus.REJECTED) {
                break;
            }
            if (outcome == TaskSubmissionStatus.APPROVED) {
                consecutive++;
            }
        }
        return consecutive;
    }

    public int approvalsMissingToExitUnderReview() {
        if (!isUnderReview()) {
            return 0;
        }
        return Math.max(0, APPROVALS_TO_EXIT_REVIEW - consecutiveApprovalsSinceUnderReview());
    }

    private List<TaskSubmission> resolvedDeliveriesNewestFirst() {
        return submissions.stream()
                .filter(submission -> submission.getAppealOf() == null)
                .filter(submission -> submission.getCreatedAt() != null)
                .sorted(Comparator.comparing(TaskSubmission::getCreatedAt).reversed())
                .toList();
    }

    private TaskSubmissionStatus effectiveOutcome(TaskSubmission delivery) {
        TaskSubmission latest = delivery;
        while (latest.getAppealedBy() != null) {
            latest = latest.getAppealedBy();
        }

        TaskSubmission current = latest;
        while (current != null) {
            TaskSubmissionStatus status = current.getStatus();
            if (status == TaskSubmissionStatus.APPROVED || status == TaskSubmissionStatus.REJECTED) {
                return status;
            }
            current = current.getAppealOf();
        }
        return TaskSubmissionStatus.PENDING;
    }
}
