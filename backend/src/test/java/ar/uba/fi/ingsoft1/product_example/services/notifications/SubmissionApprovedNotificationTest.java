package ar.uba.fi.ingsoft1.product_example.services.notifications;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionApprovedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import ar.uba.fi.ingsoft1.product_example.services.PointBalanceService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class SubmissionApprovedNotificationTest {

    private NotificationMailService mailService;
    private SubmissionApprovedNotification notification;
    private GroupMember alice;
    private GroupMember bob;
    private TaskSubmission submission;

    @BeforeEach
    void setUp() {
        mailService = mock();
        PointBalanceService pointBalanceService = mock();

        when(pointBalanceService.getBalance(any(GroupMember.class)))
                .thenReturn(new PointBalanceDTO(45.0, 0, null, 0, List.of()));
        notification = new SubmissionApprovedNotification(mailService, pointBalanceService, "http://localhost:20000");

        // Group "Family" with two members
        User aliceUser = new User("alice", "Alice", "alice@test.com", "pass", UserRole.USER, null);
        User bobUser = new User("bob", "Bob", "bob@test.com", "pass", UserRole.USER, null);
        Group group = new Group("Family", aliceUser);
        ReflectionTestUtils.setField(group, "id", 5L);
        alice = group.addMember(aliceUser, GroupRole.ADMIN);
        bob = group.addMember(bobUser, GroupRole.MEMBER);
        ReflectionTestUtils.setField(alice, "id", 11L);
        ReflectionTestUtils.setField(bob, "id", 12L);

        // Collaborative task "Cook dinner"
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
        task.getParticipantAssignments().get(0).setPointsAwarded(6.0);
        task.getParticipantAssignments().get(1).setPointsAwarded(4.0);

        // Task submitted by Alice
        submission = new TaskSubmission(task, alice, "Done");
        ReflectionTestUtils.setField(submission, "id", 7L);
        ReflectionTestUtils.setField(submission, "createdAt", Instant.parse("2026-11-17T16:54:00Z"));
    }

    @Test
    void sendsOneMailPerParticipantWithTheirPointsBalanceDateAndLink() {
        notification.on(new SubmissionApprovedEvent(submission));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(2)).sendNotification(captor.capture());
        NotificationMail aliceMail = captor.getAllValues().get(0);
        NotificationMail bobMail = captor.getAllValues().get(1);

        assertEquals(alice.getUser(), aliceMail.recipient());
        assertTrue(aliceMail.subject().contains("Family"));
        assertTrue(aliceMail.subject().contains("Cook dinner"));
        assertTrue(aliceMail.body().contains("You earned 6.0 points"));
        assertTrue(aliceMail.body().contains("45.0"));
        assertTrue(aliceMail.body().contains("Bob: 4.0 points"));
        assertTrue(aliceMail.body().contains("17/11/2026 13:54"));
        assertTrue(aliceMail.body().contains("http://localhost:20000/groups/5/tasks/3/submissions"));

        assertEquals(bob.getUser(), bobMail.recipient());
        assertTrue(bobMail.body().contains("You earned 4.0 points"));
    }

    @Test
    void doesNotSendMailToInactiveParticipant() {
        bob.leave();

        notification.on(new SubmissionApprovedEvent(submission));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(1)).sendNotification(captor.capture());
        assertEquals(alice.getUser(), captor.getValue().recipient());
    }

    @Test
    void doesNotListEachParticipantsPointsWhenTheTaskIsNotCollaborative() {
        submission.getTask().getParticipantAssignments().remove(1); // queda solo Alice

        notification.on(new SubmissionApprovedEvent(submission));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(1)).sendNotification(captor.capture());
        String body = captor.getValue().body();
        assertTrue(body.contains("You earned 6.0 points"));
        assertFalse(body.contains("Points awarded to each participant"));
    }
}
