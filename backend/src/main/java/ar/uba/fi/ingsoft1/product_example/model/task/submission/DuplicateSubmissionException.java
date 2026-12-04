package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;

public class DuplicateSubmissionException extends DuplicateEntityException {
    public DuplicateSubmissionException(TaskSubmission submission) {
        super(submission.getId(), "A submission already exists for this task and user.");
    }
}
