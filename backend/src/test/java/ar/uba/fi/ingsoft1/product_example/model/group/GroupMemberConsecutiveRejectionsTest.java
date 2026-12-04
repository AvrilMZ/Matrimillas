package ar.uba.fi.ingsoft1.product_example.model.group;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class GroupMemberConsecutiveRejectionsTest {

    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private GroupMember member;
    private GroupMember reviewer;
    private GroupMember secondReviewer;
    private Task task;

    @BeforeEach
    void setUp() {
        var ownerUser = new User("owner", "Owner", "owner@example.com", "password", UserRole.USER, null);
        var memberUser = new User("member", "Member", "member@example.com", "password", UserRole.USER, null);
        var reviewerUser = new User("reviewer", "Reviewer", "reviewer@example.com", "password", UserRole.USER, null);

        Group group = new Group("group", ownerUser);
        GroupMember owner = group.addMember(ownerUser, GroupRole.ADMIN);
        var secondReviewerUser =
                new User("reviewer_two", "Reviewer Two", "two@example.com", "password", UserRole.USER, null);
        member = group.addMember(memberUser, GroupRole.MEMBER);
        reviewer = group.addMember(reviewerUser, GroupRole.REVIEWER);
        secondReviewer = group.addMember(secondReviewerUser, GroupRole.REVIEWER);
        var category = group.addCategory("Household");

        task = new Task(
                group,
                category,
                owner,
                "Cook dinner",
                1,
                1,
                Date.from(Instant.now().plus(30, ChronoUnit.DAYS)),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                (EvidenceType) null,
                5L);
    }

    @Test
    void countsThreeConsecutiveRejectionsWithinFiveDays() {
        rejectedDelivery(NOW.minus(4, ChronoUnit.DAYS));
        rejectedDelivery(NOW.minus(2, ChronoUnit.DAYS));
        rejectedDelivery(NOW);

        assertEquals(3, member.consecutiveRejections(NOW));
    }

    @Test
    void breaksTheRunWhenADeliveryIsApproved() {
        rejectedDelivery(NOW.minus(4, ChronoUnit.DAYS));
        rejectedDelivery(NOW.minus(3, ChronoUnit.DAYS));
        approvedDelivery(NOW.minus(2, ChronoUnit.DAYS));
        rejectedDelivery(NOW);

        assertEquals(1, member.consecutiveRejections(NOW));
    }

    @Test
    void doesNotCountARejectionRevertedByAnApprovedReReview() {
        TaskSubmission original = rejectedDelivery(NOW.minus(3, ChronoUnit.DAYS));
        appealedDelivery(original, TaskReviewResult.APPROVED, NOW.minus(2, ChronoUnit.DAYS));

        assertEquals(0, member.consecutiveRejections(NOW));
    }

    @Test
    void countsOnlyTheLastOutcomeOfAReReviewChain() {
        TaskSubmission original = rejectedDelivery(NOW.minus(3, ChronoUnit.DAYS));
        appealedDelivery(original, TaskReviewResult.REJECTED, NOW.minus(1, ChronoUnit.DAYS));

        assertEquals(1, member.consecutiveRejections(NOW));
    }

    @Test
    void ignoresDeliveriesOlderThanFiveDays() {
        rejectedDelivery(NOW.minus(6, ChronoUnit.DAYS));
        rejectedDelivery(NOW.minus(1, ChronoUnit.DAYS));

        assertEquals(1, member.consecutiveRejections(NOW));
    }

    @Test
    void ignoresPendingDeliveries() {
        rejectedDelivery(NOW.minus(2, ChronoUnit.DAYS));
        TaskSubmission pending = new TaskSubmission(task, member, null, "still working");
        ReflectionTestUtils.setField(pending, "createdAt", NOW.minus(1, ChronoUnit.DAYS));
        register(pending);

        assertEquals(1, member.consecutiveRejections(NOW));
    }

    @Test
    void returnsZeroWhenThereAreNoDeliveries() {
        assertEquals(0, member.consecutiveRejections(NOW));
    }

    @Test
    void countsApprovedDeliveriesSinceUnderReview() {
        Instant since = NOW.minus(2, ChronoUnit.DAYS);
        member.markUnderReview(since);
        approvedDelivery(NOW.minus(3, ChronoUnit.DAYS));
        approvedDelivery(NOW.minus(1, ChronoUnit.DAYS));
        approvedDelivery(NOW);

        assertEquals(2, member.consecutiveApprovalsSinceUnderReview());
        assertEquals(0, member.approvalsMissingToExitUnderReview());
    }

    @Test
    void reportsOneMissingApprovalWhenOnlyOneDeliveryWasApproved() {
        member.markUnderReview(NOW.minus(2, ChronoUnit.DAYS));
        approvedDelivery(NOW.minus(1, ChronoUnit.DAYS));

        assertEquals(1, member.consecutiveApprovalsSinceUnderReview());
        assertEquals(1, member.approvalsMissingToExitUnderReview());
    }

    @Test
    void aRejectionBreaksTheApprovalRunSinceUnderReview() {
        member.markUnderReview(NOW.minus(3, ChronoUnit.DAYS));
        approvedDelivery(NOW.minus(2, ChronoUnit.DAYS));
        rejectedDelivery(NOW.minus(1, ChronoUnit.DAYS));

        assertEquals(0, member.consecutiveApprovalsSinceUnderReview());
        assertEquals(2, member.approvalsMissingToExitUnderReview());
    }

    @Test
    void approvalsBeforeUnderReviewDoNotCount() {
        Instant since = NOW.minus(2, ChronoUnit.DAYS);
        member.markUnderReview(since);
        approvedDelivery(NOW.minus(3, ChronoUnit.DAYS));

        assertEquals(0, member.consecutiveApprovalsSinceUnderReview());
        assertEquals(2, member.approvalsMissingToExitUnderReview());
    }

    @Test
    void aMemberNotUnderReviewHasNoMissingApprovals() {
        approvedDelivery(NOW.minus(1, ChronoUnit.DAYS));

        assertEquals(0, member.consecutiveApprovalsSinceUnderReview());
        assertEquals(0, member.approvalsMissingToExitUnderReview());
    }

    private TaskSubmission rejectedDelivery(Instant createdAt) {
        TaskSubmission submission = newDelivery(createdAt);
        submission.addReview(new TaskReview(submission, reviewer, TaskReviewResult.REJECTED, "Not clean"));
        return submission;
    }

    private TaskSubmission approvedDelivery(Instant createdAt) {
        TaskSubmission submission = newDelivery(createdAt);
        submission.addReview(new TaskReview(submission, reviewer, TaskReviewResult.APPROVED, "Looks good"));
        if (member.isUnderReview()) {
            submission.addReview(new TaskReview(submission, secondReviewer, TaskReviewResult.APPROVED, "Looks good"));
        }
        return submission;
    }

    private TaskSubmission appealedDelivery(TaskSubmission original, TaskReviewResult result, Instant createdAt) {
        TaskSubmission appeal = new TaskSubmission(original, "Please re-check");
        ReflectionTestUtils.setField(appeal, "createdAt", createdAt);
        appeal.addReview(new TaskReview(appeal, reviewer, result, "Re-reviewed"));
        register(appeal);
        return appeal;
    }

    private TaskSubmission newDelivery(Instant createdAt) {
        TaskSubmission submission = new TaskSubmission(task, member, null, "Done");
        ReflectionTestUtils.setField(submission, "createdAt", createdAt);
        register(submission);
        return submission;
    }

    @SuppressWarnings("unchecked")
    private void register(TaskSubmission submission) {
        List<TaskSubmission> submissions = (List<TaskSubmission>) ReflectionTestUtils.getField(member, "submissions");
        submissions.add(submission);
    }
}
