package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class TaskSubmissionNotFoundException extends NoSuchEntityException {
    public TaskSubmissionNotFoundException(Long submissionId) {
        super(submissionId, "Task submission with id: " + submissionId + " not found");
    }
}
