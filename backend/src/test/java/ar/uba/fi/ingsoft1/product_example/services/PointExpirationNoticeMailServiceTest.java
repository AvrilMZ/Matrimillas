package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class PointExpirationNoticeMailServiceTest {

    private JavaMailSender mailSender;
    private PointExpirationNoticeMailService service;

    @BeforeEach
    void setup() {
        mailSender = mock(JavaMailSender.class);
        service = new PointExpirationNoticeMailService(mailSender, "no-reply@example.com");
    }

    @Test
    void sendsNoticeWithAmountDateAndGroup() {
        service.sendNotice("pepe@test.com", "Family", 10.0, LocalDateTime.of(2026, 1, 4, 10, 0));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("pepe@test.com", sent.getTo()[0]);
        assertEquals("no-reply@example.com", sent.getFrom());
        assertTrue(sent.getSubject().contains("Family"));
        assertTrue(sent.getText().contains("10.0"));
        assertTrue(sent.getText().contains("Family"));
    }
}
