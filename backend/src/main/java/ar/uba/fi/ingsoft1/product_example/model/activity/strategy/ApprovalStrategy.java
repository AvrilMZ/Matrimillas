package ar.uba.fi.ingsoft1.product_example.model.activity.strategy;

import ar.uba.fi.ingsoft1.product_example.model.activity.ApprovalMode;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.activity.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import java.util.List;

public interface ApprovalStrategy {
    ApprovalMode getApprovalMode();

    void evaluate(TaskSubmission submission, TaskReview newReview, List<GroupMember> eligibleReviewers);
}
