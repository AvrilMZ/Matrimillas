package ar.uba.fi.ingsoft1.product_example.schemas.activity;

import ar.uba.fi.ingsoft1.product_example.model.activity.TaskReviewResult;
import jakarta.validation.constraints.NotNull;

public record TaskReviewCreateDTO(
        @NotNull(message = "The review's result is obligatory") TaskReviewResult result, String comment) {}
