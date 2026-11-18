package ar.uba.fi.ingsoft1.product_example.events;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;

/**
 * Published when a submission reaches final approval.
 *
 * @param submission Approved submission
 */
public record SubmissionApprovedEvent(TaskSubmission submission) {}
