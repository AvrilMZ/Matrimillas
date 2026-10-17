package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

public interface ApprovalStrategy {
    boolean meetsConditionsForApproval(TaskSubmission task);
}
