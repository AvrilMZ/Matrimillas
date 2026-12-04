package ar.uba.fi.ingsoft1.product_example.events;

import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

/**
 * Published when a submission reaches a rejection.
 *
 * @param submission Rejected submission
 * @param review Review that rejects the submission (contains reviewer and cause of rejection)
 */
public record SubmissionRejectedEvent(TaskSubmission submission, TaskReview review) {}
