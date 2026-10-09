package ar.uba.fi.ingsoft1.product_example.model.group.invitation;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class InvitationMailService {

    private final JavaMailSender mailSender;
    private final String frontendUrl;
    private final String fromAddress;

    InvitationMailService(
            JavaMailSender mailSender,
            @Value("${app.frontend-url}") String frontendUrl,
            @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.frontendUrl = frontendUrl;
        this.fromAddress = fromAddress;
    }

    public void sendInvitation(String recipient, String groupName, String token) {
        String invitationUrl = frontendUrl.replaceAll("/+$", "") + "/groups/invitations/" + token;
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Invitation to the group " + groupName);
        message.setText("You were invited to the group \"" + groupName + "\".\n\n"
                + "To view and accept the invitation, go to:\n"
                + invitationUrl);
        mailSender.send(message);
    }
}
