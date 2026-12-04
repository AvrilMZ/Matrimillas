package ar.uba.fi.ingsoft1.product_example.model.task.review;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;

public class DuplicateTaskReviewException extends ConflictException {
    public DuplicateTaskReviewException(Long submissionId, String username) {
        super(submissionId, "The user " + username + " already sent a task review for submission " + submissionId);
    }
}
