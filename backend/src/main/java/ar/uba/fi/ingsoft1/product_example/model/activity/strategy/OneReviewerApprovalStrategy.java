package ar.uba.fi.ingsoft1.product_example.model.activity.strategy;

import ar.uba.fi.ingsoft1.product_example.model.activity.*;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class OneReviewerApprovalStrategy implements ApprovalStrategy {

    @Override
    public ApprovalMode getApprovalMode() {
        return ApprovalMode.ONE_REVIEWER;
    }

    @Override
    public void evaluate(TaskSubmission submission, TaskReview newReview, List<GroupMember> eligibleReviewers) {
        if (newReview.getResult() == TaskReviewResult.REJECTED) {
            submission.setStatus(TaskSubmissionStatus.REJECTED);
            return;
        }

        submission.setStatus(TaskSubmissionStatus.APPROVED);
        submission.setCompletedAt(LocalDateTime.now());
        submission.getActivity().setStatus(ActivityStatus.COMPLETED);
        // TODO: Acreditar puntos al usuario
    }
}
