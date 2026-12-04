package ar.uba.fi.ingsoft1.product_example.services.notifications;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.events.SubmissionRejectedEvent;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
class SubmissionRejectedNotification {

    private final NotificationMailService notificationMailService;
    private final String frontendUrl;

    SubmissionRejectedNotification(
            NotificationMailService notificationMailService, @Value("${app.frontend-url}") String frontendUrl) {
        this.notificationMailService = notificationMailService;
        this.frontendUrl = frontendUrl;
    }

    @EventListener
    void on(SubmissionRejectedEvent event) {
        TaskSubmission submission = event.submission();
        TaskReview review = event.review();
        Task task = submission.getTask();
        Group group = task.getGroup();
        List<TaskParticipant> participants = task.getParticipantAssignments();

        String submissionsUrl = frontendUrl.replaceAll("/+$", "") + "/groups/" + group.getId() + "/tasks/"
                + task.getId() + "/submissions";
        String submissionAppealUrl = submissionsUrl + "/" + event.submission().getId() + "/appeal";
        String submittedAt = ArgentinaTime.formatDateTime(submission.getCreatedAt());
        String subject = "[" + group.getName() + "] Your submission for \"" + task.getTitle() + "\" was rejected";

        // One mail per participant
        for (TaskParticipant participant : participants) {
            GroupMember member = participant.getParticipant();
            if (!member.isActive()) {
                continue;
            }
            String body = "Your submission for the task \"" + task.getTitle() + "\" in the group \""
                    + group.getName() + "\" was rejected by "
                    + review.getReviewer().getUser().getDisplayName() + ".\n\n"
                    + "Submitted on " + submittedAt + "\n";

            if (review.getComment() != null && !review.getComment().isBlank()) {
                body += "Cause of rejection: \"" + review.getComment() + "\".\n";
            }

            if (!submission.canBeAppealed()) {
                body += "This decision is final. The rejection cannot be appealed anymore.\n";
            } else if (member.equals(submission.getSubmitter())) {
                body += "You can request a re-review: " + submissionAppealUrl + "\n";
            } else {
                body += "The submitter can request a re-review.\n";
            }

            body += "\nSee more details about the submission: " + submissionsUrl;
            notificationMailService.sendNotification(new NotificationMail(member.getUser(), subject, body));
        }
    }
}
