package ar.uba.fi.ingsoft1.product_example.services.notifications;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionApprovedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.services.PointBalanceService;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class SubmissionApprovedNotification {

    private final NotificationMailService notificationMailService;
    private final PointBalanceService pointBalanceService;
    private final String frontendUrl;

    SubmissionApprovedNotification(
            NotificationMailService notificationMailService,
            PointBalanceService pointBalanceService,
            @Value("${app.frontend-url}") String frontendUrl) {
        this.notificationMailService = notificationMailService;
        this.pointBalanceService = pointBalanceService;
        this.frontendUrl = frontendUrl;
    }

    @EventListener
    void on(SubmissionApprovedEvent event) {
        TaskSubmission submission = event.submission();
        Task task = submission.getTask();
        Group group = task.getGroup();
        List<TaskParticipant> participants = task.getParticipantAssignments();

        String submissionsUrl = frontendUrl.replaceAll("/+$", "") + "/groups/" + group.getId() + "/tasks/"
                + task.getId() + "/submissions";
        String submittedAt = ArgentinaTime.formatDateTime(submission.getCreatedAt());
        String subject = "[" + group.getName() + "] Your submission for \"" + task.getTitle() + "\" was approved";

        // One mail per participant
        for (TaskParticipant participant : participants) {
            GroupMember member = participant.getParticipant();
            if (!member.isActive()) {
                continue;
            }
            double balance = pointBalanceService.getBalance(member).groupBalance();
            String body = "Your submission for the task \"" + task.getTitle() + "\" in the group \""
                    + group.getName() + "\" was approved.\n\n"
                    + "You earned " + participant.getPointsAwarded() + " points.\n"
                    + "Your balance in the group is now " + balance + " points.\n"
                    + participantsSummary(participants)
                    + "\nSubmitted on " + submittedAt
                    + "\nSee more details about the submission: " + submissionsUrl;
            notificationMailService.sendNotification(new NotificationMail(member.getUser(), subject, body));
        }
    }

    // For collaborative tasks
    private String participantsSummary(List<TaskParticipant> participants) {
        if (participants.size() <= 1) {
            return "";
        }
        StringBuilder summary = new StringBuilder("\nPoints awarded to each participant:\n");
        for (TaskParticipant participant : participants) {
            summary.append("- ")
                    .append(participant.getParticipant().getUser().getDisplayName())
                    .append(": ")
                    .append(participant.getPointsAwarded())
                    .append(" points\n");
        }
        return summary.toString();
    }
}
