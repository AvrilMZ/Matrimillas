package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReview;
import ar.uba.fi.ingsoft1.product_example.model.task.review.TaskReviewResult;
import java.time.LocalDateTime;

public record TaskReviewDTO(
        Long id,
        Long submissionId,
        String reviewerUsername,
        TaskReviewResult result,
        String comment,
        LocalDateTime createdAt) {
    public static TaskReviewDTO fromEntity(TaskReview review) {
        return new TaskReviewDTO(
                review.getId(),
                review.getSubmission().getId(),
                review.getReviewer().getUser().getUsername(),
                review.getResult(),
                review.getComment(),
                review.getCreatedAt());
    }
}
