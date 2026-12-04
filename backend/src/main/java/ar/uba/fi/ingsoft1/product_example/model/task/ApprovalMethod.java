package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

public enum ApprovalMethod implements ApprovalStrategy {
    NO_APPROVAL_NEEDED {
        @Override
        public boolean meetsConditionsForApproval(TaskSubmission submission) {
            return true;
        }

        @Override
        public int requiredApprovals(TaskSubmission submission) {
            return 0;
        }
    },
    ONE_REVIEWER_APPROVED {
        @Override
        public boolean meetsConditionsForApproval(TaskSubmission task) {
            return task.getReviews().stream().anyMatch(review -> review.getResult() == TaskReviewResult.APPROVED);
        }

        @Override
        public int requiredApprovals(TaskSubmission submission) {
            return 1;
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

        @Override
        public int requiredApprovals(TaskSubmission submission) {
            return submission.getEligibleReviewers().size();
        }
    };

    public abstract int requiredApprovals(TaskSubmission submission);
}
