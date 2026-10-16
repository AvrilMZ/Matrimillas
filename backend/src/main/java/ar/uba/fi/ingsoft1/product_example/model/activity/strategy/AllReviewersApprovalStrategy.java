package ar.uba.fi.ingsoft1.product_example.model.activity.strategy;

import ar.uba.fi.ingsoft1.product_example.model.activity.*;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AllReviewersApprovalStrategy implements ApprovalStrategy {

    @Override
    public ApprovalMode getApprovalMode() {
        return ApprovalMode.ALL_REVIEWERS;
    }

    @Override
    public void evaluate(TaskSubmission submission, TaskReview newReview, List<GroupMember> eligibleReviewers) {
        if (newReview.getResult() == TaskReviewResult.REJECTED) {
            submission.setStatus(TaskSubmissionStatus.REJECTED);
            return;
        }

        long approvedReviewsCount = submission.getReviews().stream()
                .filter(r -> r.getResult() == TaskReviewResult.APPROVED)
                .count();

        if (approvedReviewsCount >= eligibleReviewers.size()) {
            submission.setStatus(TaskSubmissionStatus.APPROVED);
            submission.setCompletedAt(LocalDateTime.now());
            submission.getActivity().setStatus(ActivityStatus.COMPLETED);
            // TODO: Acreditar puntos al usuario
        }
    }
}
