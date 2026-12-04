package ar.uba.fi.ingsoft1.product_example.services;

import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
class PointExpirationNoticeMailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    PointExpirationNoticeMailService(JavaMailSender mailSender, @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendNotice(String recipient, String groupName, double amount, LocalDateTime expiresAt) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Your points in " + groupName + " expire soon");
        message.setText("You have " + amount + " points in the group \"" + groupName
                + "\" that expire on " + expiresAt + ".\n\n"
                + "Use them before they expire.");
        mailSender.send(message);
    }
}
