package ar.uba.fi.ingsoft1.product_example.services.notifications;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class NotificationMailServiceTest {

    private JavaMailSender mailSender;
    private NotificationMailService service;
    private User user;

    @BeforeEach
    void setup() {
        mailSender = mock(JavaMailSender.class);
        service = new NotificationMailService(mailSender, "no-reply@example.com");
        user = new User("pelusa", "Pelusa", "pelusa@test.com", "123", UserRole.USER, LocalDate.of(2026, 6, 14));
    }

    @Test
    void sendsMailToActiveUser() {
        service.sendNotification(new NotificationMail(user, "Subject", "Body"));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("pelusa@test.com", sent.getTo()[0]);
        assertEquals("no-reply@example.com", sent.getFrom());
        assertEquals("Subject", sent.getSubject());
        assertEquals("Body", sent.getText());
    }

    @Test
    void doesNotSendMailToSuspendedUser() {
        user.suspend();
        service.sendNotification(new NotificationMail(user, "Subject", "Body"));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void doesNotSendMailToDeletedUser() {
        user.markDeleted("deleted", "deleted@test.com");
        service.sendNotification(new NotificationMail(user, "Subject", "Body"));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void doesNotThrowWhenMailFails() {
        doThrow(new MailSendException("down")).when(mailSender).send(any(SimpleMailMessage.class));
        assertDoesNotThrow(() -> service.sendNotification(new NotificationMail(user, "Subject", "Body")));

        verify(mailSender).send(any(SimpleMailMessage.class));
    }
}
