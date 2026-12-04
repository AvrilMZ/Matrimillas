package ar.uba.fi.ingsoft1.product_example.services.notifications;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionReviewRequestedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class SubmissionReviewRequestedNotification {

    private final NotificationMailService notificationMailService;
    private final String frontendUrl;

    SubmissionReviewRequestedNotification(
            NotificationMailService notificationMailService, @Value("${app.frontend-url}") String frontendUrl) {
        this.notificationMailService = notificationMailService;
        this.frontendUrl = frontendUrl;
    }

    @EventListener
    void on(SubmissionReviewRequestedEvent event) {
        TaskSubmission submission = event.submission();
        Task task = submission.getTask();
        Group group = task.getGroup();

        String submissionsUrl = frontendUrl.replaceAll("/+$", "") + "/groups/" + group.getId() + "/tasks/"
                + task.getId() + "/submissions";
        String subject = "[" + group.getName() + "] New review requested for \"" + task.getTitle() + "\"";

        // One mail per reviewer
        for (GroupMember reviewer : submission.getEligibleReviewers()) {
            String body = submission.getSubmitter().getUser().getDisplayName()
                    + " requested review for the task \"" + task.getTitle() + "\" in the group \""
                    + group.getName() + "\".\n\n";

            if (submission.getAppealOf() != null) {
                body +=
                        "This is a review requested after rejection. If you reject this submission again, it will be the final decision."
                                + "\nPrevious submission made on "
                                + ArgentinaTime.formatDateTime(
                                        submission.getAppealOf().getCreatedAt()) + "\n\n";
            }

            body += "Valuation of the task: " + task.getValuation() + " points.\n"
                    + "\nSee more details about the submission: " + submissionsUrl;
            notificationMailService.sendNotification(new NotificationMail(reviewer.getUser(), subject, body));
        }
    }
}
