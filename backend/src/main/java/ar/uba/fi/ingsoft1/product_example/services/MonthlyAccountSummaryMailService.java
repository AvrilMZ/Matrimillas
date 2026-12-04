package ar.uba.fi.ingsoft1.product_example.services;

import java.time.YearMonth;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
class MonthlyAccountSummaryMailService {

    private final JavaMailSender mailSender;
    private final String fromAddress;

    MonthlyAccountSummaryMailService(JavaMailSender mailSender, @Value("${app.mail.from}") String fromAddress) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
    }

    public void sendSummary(
            String recipient,
            String groupName,
            YearMonth period,
            double initialBalance,
            double taskCredits,
            double bonusCredits,
            double transferCredits,
            double rewardDebits,
            double transferDebits,
            double expirationDebits,
            double finalBalance) {
        double totalCredits = taskCredits + bonusCredits + transferCredits;
        double totalDebits = rewardDebits + transferDebits + expirationDebits;

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(recipient);
        message.setSubject("Monthly account summary for " + groupName + " - " + period);
        message.setText("Monthly account summary for group \"" + groupName + "\"\n"
                + "Period: " + period + "\n\n"
                + "Initial balance: " + initialBalance + "\n\n"
                + "Credits:\n"
                + "  Approved tasks: " + taskCredits + "\n"
                + "  Bonus and combos: " + bonusCredits + "\n"
                + "  Transfers received: " + transferCredits + "\n"
                + "  Total credits: " + totalCredits + "\n\n"
                + "Debits:\n"
                + "  Redemptions: " + rewardDebits + "\n"
                + "  Transfers sent: " + transferDebits + "\n"
                + "  Expirations: " + expirationDebits + "\n"
                + "  Total debits: " + totalDebits + "\n\n"
                + "Final balance: " + finalBalance + "\n");
        mailSender.send(message);
    }
}
