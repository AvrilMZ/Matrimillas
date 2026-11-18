package ar.uba.fi.ingsoft1.product_example.services.notifications;

import ar.uba.fi.ingsoft1.product_example.events.DebtThresholdEvaluatedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.DebtAlertLevel;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class DebtThresholdNotification {

    private final NotificationMailService notificationMailService;

    @EventListener
    void on(DebtThresholdEvaluatedEvent event) {
        GroupMember member = event.member();
        Group group = member.getGroup();
        DebtAlertLevel level = event.level();

        if (level == DebtAlertLevel.NONE || !member.shouldSendDebtAlert(level)) {
            member.observeDebtAlert(level);
            return;
        }

        String subject = "Your debt in \"" + group.getName() + "\" is close to the group limit";
        String body = "Your current balance in the group \"" + group.getName() + "\" is " + event.balance()
                + " points.\n"
                + "Debt limit: " + event.debtLimit() + " points.\n"
                + "Your current debt is " + event.debt() + " points.\n";

        if (level == DebtAlertLevel.LIMIT_REACHED) {
            body +=
                    "\nYou have reached the group's debt limit. You cannot make new reward redemptions until you reduce your debt.\n";
        }

        boolean sent = notificationMailService.sendNotification(new NotificationMail(member.getUser(), subject, body));
        if (sent) {
            member.markDebtAlertSent(level, Instant.now());
        }
    }
}
