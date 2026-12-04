package ar.uba.fi.ingsoft1.product_example.services.notifications;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.events.DebtThresholdEvaluatedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.DebtAlertLevel;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class DebtThresholdNotificationTest {

    private NotificationMailService mailService;
    private DebtThresholdNotification notification;
    private GroupMember member;

    @BeforeEach
    void setUp() {
        mailService = mock();
        when(mailService.sendNotification(any())).thenReturn(true);
        notification = new DebtThresholdNotification(mailService);

        User user = new User("ana", "Ana", "ana@test.com", "password", UserRole.USER, null);
        Group group = new Group("Family", user);
        group.changeDebtLimit(50);
        member = new GroupMember(group, user, GroupRole.MEMBER);
    }

    @Test
    void sendsWarningWithBalanceLimitAndDebtWhenEnteringWarningLevel() {
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService).sendNotification(captor.capture());
        NotificationMail mail = captor.getValue();
        assertEquals(member.getUser(), mail.recipient());
        assertTrue(mail.subject().contains("Family"));
        assertTrue(mail.body().contains("-40.0 points"));
        assertTrue(mail.body().contains("Debt limit: 50 points"));
        assertTrue(mail.body().contains("40.0 points"));
        assertFalse(mail.body().contains("cannot make new reward redemptions"));
        assertEquals(DebtAlertLevel.WARNING, member.getLastDebtAlertLevel());
        assertNotNull(member.getLastDebtAlertSentAt());
    }

    @Test
    void doesNotSendAnotherMailWhileRemainingInWarningLevel() {
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));
        notification.on(event(DebtAlertLevel.WARNING, -41, 41));

        verify(mailService, times(1)).sendNotification(any());
    }

    @Test
    void sendsSpecificNoticeWhenEscalatingToLimitReached() {
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));
        notification.on(event(DebtAlertLevel.LIMIT_REACHED, -50, 50));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(mailService, times(2)).sendNotification(captor.capture());
        assertTrue(captor.getAllValues().get(1).body().contains("cannot make new reward redemptions"));
        assertEquals(DebtAlertLevel.LIMIT_REACHED, member.getLastDebtAlertLevel());
    }

    @Test
    void doesNotSendMailWhenAlreadyAtLimitReachedLevel() {
        notification.on(event(DebtAlertLevel.LIMIT_REACHED, -50, 50));
        notification.on(event(DebtAlertLevel.LIMIT_REACHED, -50, 50));

        verify(mailService, times(1)).sendNotification(any());
    }

    @Test
    void resetsStateWhenDebtFallsBelowThresholdAndWarnsAgainLater() {
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));
        notification.on(event(DebtAlertLevel.NONE, 5, 0));

        assertEquals(DebtAlertLevel.NONE, member.getLastDebtAlertLevel());
        assertNull(member.getLastDebtAlertSentAt());

        notification.on(event(DebtAlertLevel.WARNING, -40, 40));

        verify(mailService, times(2)).sendNotification(any());
    }

    @Test
    void downgradesStateWhenDebtFallsBackToWarningAllowsNewLimitNotice() {
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));
        notification.on(event(DebtAlertLevel.LIMIT_REACHED, -50, 50));
        notification.on(event(DebtAlertLevel.WARNING, -45, 45));

        assertEquals(DebtAlertLevel.WARNING, member.getLastDebtAlertLevel());
        verify(mailService, times(2)).sendNotification(any());

        notification.on(event(DebtAlertLevel.LIMIT_REACHED, -50, 50));

        verify(mailService, times(3)).sendNotification(any());
    }

    @Test
    void doesNotMarkAlertAsSentWhenMailFails() {
        when(mailService.sendNotification(any())).thenReturn(false);

        notification.on(event(DebtAlertLevel.WARNING, -40, 40));

        assertEquals(DebtAlertLevel.NONE, member.getLastDebtAlertLevel());
        assertNull(member.getLastDebtAlertSentAt());

        when(mailService.sendNotification(any())).thenReturn(true);
        notification.on(event(DebtAlertLevel.WARNING, -40, 40));

        verify(mailService, times(2)).sendNotification(any());
        assertEquals(DebtAlertLevel.WARNING, member.getLastDebtAlertLevel());
    }

    private DebtThresholdEvaluatedEvent event(DebtAlertLevel level, double balance, double debt) {
        return new DebtThresholdEvaluatedEvent(member, balance, 50, debt, level);
    }
}
