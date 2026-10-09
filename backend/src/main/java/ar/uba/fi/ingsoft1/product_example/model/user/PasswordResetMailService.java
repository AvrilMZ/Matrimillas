package ar.uba.fi.ingsoft1.product_example.model.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class PasswordResetMailService {

    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String fromAddress;

    public PasswordResetMailService(
            JavaMailSender mailSender,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.fromAddress = fromAddress;
    }

    public void sendResetPasswordMail(String recipient, String token) {
        String resetUrl = frontendUrl.replaceAll("/+$", "") + "/reset-password?token=" + token;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Reset your password");
        message.setText("We received a request to reset your password.\n\n"
                + "To set a new password, go to:\n"
                + resetUrl + "\n\n"
                + "If you did not request this, please ignore this email.");
        mailSender.send(message);
    }
}
