package ar.uba.fi.ingsoft1.product_example.services.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionReviewRequestedEvent;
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
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class SubmissionReviewRequestedNotificationTest {

    private NotificationMailService mailService;
    private SubmissionReviewRequestedNotification notification;
    private GroupMember bob;
    private GroupMember carol;
    private TaskSubmission submission;

    @BeforeEach
    void setUp() {
        mailService = mock();
        notification = new SubmissionReviewRequestedNotification(mailService, "http://localhost:20000");

        // Group "Family": Alice (owner) submits the task, Bob and Carol review it, Dave is a member
        User aliceUser = new User("alice", "Alice", "alice@test.com", "pass", UserRole.USER, null);
        User bobUser = new User("bob", "Bob", "bob@test.com", "pass", UserRole.USER, null);
        User carolUser = new User("carol", "Carol", "carol@test.com", "pass", UserRole.USER, null);
        User daveUser = new User("dave", "Dave", "dave@test.com", "pass", UserRole.USER, null);
        Group group = new Group("Family", aliceUser);
        ReflectionTestUtils.setField(group, "id", 5L);
        GroupMember alice = group.addMember(aliceUser, GroupRole.ADMIN);
        bob = group.addMember(bobUser, GroupRole.REVIEWER);
        carol = group.addMember(carolUser, GroupRole.REVIEWER);
        GroupMember dave = group.addMember(daveUser, GroupRole.MEMBER);
        ReflectionTestUtils.setField(alice, "id", 11L);
        ReflectionTestUtils.setField(bob, "id", 12L);
        ReflectionTestUtils.setField(carol, "id", 13L);
        ReflectionTestUtils.setField(dave, "id", 14L);

        // Task "Cook dinner"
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
        task.addParticipant(alice);

        // Alice's submission
        submission = new TaskSubmission(task, alice, "Done");
        ReflectionTestUtils.setField(submission, "id", 7L);
        ReflectionTestUtils.setField(submission, "createdAt", Instant.parse("2026-11-17T16:54:00Z"));
    }

    // Returns sent mails
    private List<NotificationMail> sentMails(int expected) {
        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(expected)).sendNotification(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void sendsRequestToEachReviewerButNotToTheSubmitterNorToCommonMembers() {
        notification.on(new SubmissionReviewRequestedEvent(submission));

        List<NotificationMail> mails = sentMails(2);
        assertEquals(bob.getUser(), mails.get(0).recipient());
        assertEquals(carol.getUser(), mails.get(1).recipient());
    }

    @Test
    void requestShowsTaskSubmitterPointsAndLink() {
        notification.on(new SubmissionReviewRequestedEvent(submission));

        NotificationMail mail = sentMails(2).get(0);
        assertTrue(mail.subject().contains("Family"));
        assertTrue(mail.subject().contains("Cook dinner"));
        assertTrue(mail.body().contains("Alice"));
        assertTrue(mail.body().contains("10.0 points"));
        assertTrue(mail.body().contains("http://localhost:20000/groups/5/tasks/3/submissions"));
        assertFalse(mail.body().contains("after rejection"));
    }

    @Test
    void reReviewRequestIsNotSentToTheReviewerWhoRejectedAndShowsThePreviousDate() {
        submission.addReview(new TaskReview(submission, bob, TaskReviewResult.REJECTED, "Not clean"));
        TaskSubmission reReview = new TaskSubmission(submission, "Now it is clean");
        ReflectionTestUtils.setField(reReview, "id", 8L);

        notification.on(new SubmissionReviewRequestedEvent(reReview));

        List<NotificationMail> mails = sentMails(1);
        assertEquals(carol.getUser(), mails.get(0).recipient());
        assertTrue(mails.get(0).body().contains("after rejection"));
        assertTrue(mails.get(0).body().contains("17/11/2026 13:54"));
    }

    @Test
    void reviewerWhoParticipatesInTheTaskDoesNotGetTheRequest() {
        Task task = submission.getTask();
        ReflectionTestUtils.setField(task, "maxParticipants", 2);
        task.addParticipant(bob);

        notification.on(new SubmissionReviewRequestedEvent(submission));

        List<NotificationMail> mails = sentMails(1);
        assertEquals(carol.getUser(), mails.get(0).recipient());
    }
}
