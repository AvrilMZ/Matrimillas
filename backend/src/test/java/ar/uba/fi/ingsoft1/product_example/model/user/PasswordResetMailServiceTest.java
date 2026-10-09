package ar.uba.fi.ingsoft1.product_example.model.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PasswordResetMailServiceTest {

    private JavaMailSender mailSender;
    private PasswordResetMailService passwordResetMailService;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        passwordResetMailService = new PasswordResetMailService(
                mailSender,
                "http://localhost:20000",
                "no-reply@example.com"
        );
    }

    @Test
    void sendResetPasswordMail_sendsProperlyFormattedMessage() {
        String recipient = "user@example.com";
        String token = "sample-token-123";

        passwordResetMailService.sendResetPasswordMail(recipient, token);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sentMessage = captor.getValue();
        assert sentMessage.getTo() != null;
        assertEquals("user@example.com", sentMessage.getTo()[0]);
        assertEquals("no-reply@example.com", sentMessage.getFrom());
        assertEquals("Reset your password", sentMessage.getSubject());
        assert sentMessage.getText() != null;
        assertTrue(sentMessage.getText().contains("http://localhost:20000/reset-password?token=sample-token-123"));
    }
}