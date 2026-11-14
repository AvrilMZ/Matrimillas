package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import java.time.YearMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

class MonthlyAccountSummaryMailServiceTest {

    private JavaMailSender mailSender;
    private MonthlyAccountSummaryMailService service;

    @BeforeEach
    void setup() {
        mailSender = mock(JavaMailSender.class);
        service = new MonthlyAccountSummaryMailService(mailSender, "no-reply@example.com");
    }

    @Test
    void sendsSummaryWithPeriodBalancesAndBreakdown() {
        service.sendSummary("pepe@test.com", "Family", YearMonth.of(2026, 10), 5.0, 3.0, 2.0, 1.0, 1.0, 1.0, 1.0, 8.0);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());

        SimpleMailMessage sent = captor.getValue();
        assertEquals("pepe@test.com", sent.getTo()[0]);
        assertEquals("no-reply@example.com", sent.getFrom());
        assertTrue(sent.getSubject().contains("Family"));
        assertTrue(sent.getText().contains("2026-10"));
        assertTrue(sent.getText().contains("Initial balance: 5.0"));
        assertTrue(sent.getText().contains("Final balance: 8.0"));
        assertTrue(sent.getText().contains("Approved tasks: 3.0"));
        assertTrue(sent.getText().contains("Redemptions: 1.0"));
    }
}
