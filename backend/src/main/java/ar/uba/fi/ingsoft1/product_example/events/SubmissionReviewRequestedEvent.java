package ar.uba.fi.ingsoft1.product_example.events;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

/**
 * Published when a submission is sent to review.
 *
 * @param submission Submission sent to review
 */
public record SubmissionReviewRequestedEvent(TaskSubmission submission) {}
