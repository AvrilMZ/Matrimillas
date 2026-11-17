package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class TaskSubmissionApprovalsTest {

    private static final Instant NOW = Instant.parse("2026-03-10T12:00:00Z");

    private GroupMember submitter;
    private GroupMember firstReviewer;
    private GroupMember secondReviewer;
    private TaskSubmission submission;

    @BeforeEach
    void setUp() {
        var ownerUser = new User("owner", "Owner", "owner@example.com", "password", UserRole.USER, null);
        var submitterUser = new User("member", "Member", "member@example.com", "password", UserRole.USER, null);
        var firstReviewerUser =
                new User("reviewer_one", "Reviewer One", "one@example.com", "password", UserRole.USER, null);
        var secondReviewerUser =
                new User("reviewer_two", "Reviewer Two", "two@example.com", "password", UserRole.USER, null);

        Group group = new Group("group", ownerUser);
        GroupMember owner = group.addMember(ownerUser, GroupRole.ADMIN);
        submitter = group.addMember(submitterUser, GroupRole.MEMBER);
        firstReviewer = group.addMember(firstReviewerUser, GroupRole.REVIEWER);
        secondReviewer = group.addMember(secondReviewerUser, GroupRole.REVIEWER);
        var category = group.addCategory("Household");

        Task task = new Task(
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
        submission = new TaskSubmission(task, submitter, null, "Done");
        ReflectionTestUtils.setField(submission, "createdAt", NOW);
    }

    @Test
    void usesTheTaskApprovalMethodWhenSubmitterIsNotUnderReview() {
        assertEquals(0, submission.getCurrentApprovals());
        assertEquals(1, submission.getRequiredApprovals());

        submission.addReview(new TaskReview(submission, firstReviewer, TaskReviewResult.APPROVED, "ok"));

        assertEquals(1, submission.getCurrentApprovals());
        assertEquals(1, submission.getRequiredApprovals());
        assertEquals(TaskSubmissionStatus.APPROVED, submission.getStatus());
    }

    @Test
    void underReviewNeedsTwoDistinctApprovers() {
        submitter.markUnderReview(NOW);
        submission.addReview(new TaskReview(submission, firstReviewer, TaskReviewResult.APPROVED, "ok"));

        assertEquals(1, submission.getCurrentApprovals());
        assertEquals(2, submission.getRequiredApprovals());
        assertEquals(TaskSubmissionStatus.PENDING, submission.getStatus());
        assertEquals(true, submission.isSubmitterUnderReview());

        submission.addReview(new TaskReview(submission, secondReviewer, TaskReviewResult.APPROVED, "ok"));

        assertEquals(2, submission.getCurrentApprovals());
        assertEquals(TaskSubmissionStatus.APPROVED, submission.getStatus());
    }
}
