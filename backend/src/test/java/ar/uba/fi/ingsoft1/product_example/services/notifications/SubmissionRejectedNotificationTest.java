package ar.uba.fi.ingsoft1.product_example.services.notifications;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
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
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class SubmissionRejectedNotificationTest {

    private NotificationMailService mailService;
    private SubmissionRejectedNotification notification;
    private GroupMember alice;
    private GroupMember carol;
    private TaskSubmission submission;

    @BeforeEach
    void setUp() {
        mailService = mock(NotificationMailService.class);
        notification = new SubmissionRejectedNotification(mailService, "http://localhost:20000");

        // Group "Family": Alice and Bob are participants, Carol makes de review
        User aliceUser = new User("alice", "Alice", "alice@test.com", "pass", UserRole.USER, null);
        User bobUser = new User("bob", "Bob", "bob@test.com", "pass", UserRole.USER, null);
        User carolUser = new User("carol", "Carol", "carol@test.com", "pass", UserRole.USER, null);
        Group group = new Group("Family", aliceUser);
        ReflectionTestUtils.setField(group, "id", 5L);
        alice = group.addMember(aliceUser, GroupRole.ADMIN);
        GroupMember bob = group.addMember(bobUser, GroupRole.MEMBER);
        carol = group.addMember(carolUser, GroupRole.REVIEWER);
        ReflectionTestUtils.setField(alice, "id", 11L);
        ReflectionTestUtils.setField(bob, "id", 12L);
        ReflectionTestUtils.setField(carol, "id", 13L);

        // Tarea colaborativa "Cook dinner" (id 3) con Alice y Bob
        GroupCategory category = group.addCategory("Household");
        Task task = new Task(
                group,
                category,
                alice,
                "Cook dinner",
                1,
                1,
                ArgentinaTime.dateAtEndOfDay(LocalDate.now().plusDays(1)),
                ApprovalMethod.ONE_REVIEWER_APPROVED,
                TaskPriority.MEDIUM,
                EvidenceType.IMAGE,
                10L);
        ReflectionTestUtils.setField(task, "id", 3L);
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        task.addParticipant(alice);
        task.addParticipant(bob);

        // Task submitted by Alice
        submission = new TaskSubmission(task, alice, "Done");
        ReflectionTestUtils.setField(submission, "id", 7L);
        ReflectionTestUtils.setField(submission, "createdAt", Instant.parse("2026-11-17T16:54:00Z"));
    }

    // Carol rejects the submission with a comment
    private SubmissionRejectedEvent rejectionOf(TaskSubmission rejected, String comment) {
        TaskReview review = new TaskReview(rejected, carol, TaskReviewResult.REJECTED, comment);
        rejected.addReview(review);
        return new SubmissionRejectedEvent(rejected, review);
    }

    @Test
    void onlyTheSubmitterGetsTheAppealLinkWhenTheRejectionCanBeAppealed() {
        notification.on(rejectionOf(submission, "Not clean"));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(2)).sendNotification(captor.capture());
        String aliceBody = captor.getAllValues().get(0).body();
        String bobBody = captor.getAllValues().get(1).body();

        assertTrue(aliceBody.contains("Carol"));
        assertTrue(aliceBody.contains("Not clean"));
        assertTrue(aliceBody.contains("17/11/2026 13:54"));
        assertTrue(aliceBody.contains("http://localhost:20000/groups/5/tasks/3/submissions/7/appeal"));
        assertFalse(bobBody.contains("/appeal"));
    }

    @Test
    void rejectionOfAReReviewIsFinalAndHasNoAppealLink() {
        rejectionOf(submission, "Not clean");
        TaskSubmission reReview = new TaskSubmission(submission, "Now it is clean");
        ReflectionTestUtils.setField(reReview, "id", 8L);
        ReflectionTestUtils.setField(reReview, "createdAt", Instant.parse("2026-11-18T10:00:00Z"));

        notification.on(rejectionOf(reReview, "Still not clean"));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(2)).sendNotification(captor.capture());
        String aliceBody = captor.getAllValues().get(0).body();

        assertTrue(aliceBody.contains("final"));
        assertFalse(aliceBody.contains("/appeal"));
    }

    @Test
    void doesNotShowTheReasonWhenTheReviewerLeftItBlank() {
        notification.on(rejectionOf(submission, "   "));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(2)).sendNotification(captor.capture());

        assertFalse(captor.getAllValues().get(0).body().contains("Cause of rejection"));
    }

    @Test
    void doesNotSendMailToParticipantWhoLeftTheGroup() {
        GroupMember bob =
                submission.getTask().getParticipantAssignments().get(1).getParticipant();
        bob.leave();

        notification.on(rejectionOf(submission, "Not clean"));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(1)).sendNotification(captor.capture());
        assertEquals(alice.getUser(), captor.getValue().recipient());
    }
}
