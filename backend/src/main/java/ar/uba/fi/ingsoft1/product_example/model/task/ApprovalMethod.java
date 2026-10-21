package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

public enum ApprovalMethod implements ApprovalStrategy {
    NO_APPROVAL_NEEDED {
        @Override
        public boolean meetsConditionsForApproval(TaskSubmission submission) {
            return true;
        }
    },
    ONE_REVIEWER_APPROVED {
        @Override
        public boolean meetsConditionsForApproval(TaskSubmission task) {
            return task.getReviews().stream().anyMatch(review -> review.getResult() == TaskReviewResult.APPROVED);
        }
    },
    ALL_REVIEWERS_APPROVED {
        @Override
        public boolean meetsConditionsForApproval(TaskSubmission submission) {
            var reviewers = submission.getEligibleReviewers();
            if (reviewers.isEmpty()) return false;

            return reviewers.stream().allMatch(member -> submission.getReviews().stream()
                    .anyMatch(review -> review.getReviewer()
                                    .getUser()
                                    .getUsername()
                                    .equals(member.getUser().getUsername())
                            && review.getResult() == TaskReviewResult.APPROVED));
        }
    }
}
