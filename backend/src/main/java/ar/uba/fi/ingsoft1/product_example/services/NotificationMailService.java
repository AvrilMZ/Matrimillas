package ar.uba.fi.ingsoft1.product_example.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
class NotificationMailService {
    private final JavaMailSender mailSender;
    private final String fromAddress;

    NotificationMailService(
            JavaMailSender mailSender,
            @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendNotification(NotificationMail mail) {
        if (!mail.recipient().isEnabled()) {
            return;
        }
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(mail.recipient().getEmail());
        message.setSubject(mail.subject());
        message.setText(mail.body());
        mailSender.send(message);
    }
}
