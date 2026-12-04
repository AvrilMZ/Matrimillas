package ar.uba.fi.ingsoft1.product_example.services.notifications;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
class NotificationMailService {
    private final JavaMailSender mailSender;
    private final String fromAddress;

    NotificationMailService(JavaMailSender mailSender, @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public boolean sendNotification(NotificationMail mail) {
        if (!mail.recipient().isEnabled()) {
            return false;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(mail.recipient().getEmail());
        message.setSubject(mail.subject());
        message.setText(mail.body());
        try {
            mailSender.send(message);
            return true;
        } catch (MailException e) {
            log.warn("Could not send notification to {}", mail.recipient().getEmail(), e);
            return false;
        }
    }
}
