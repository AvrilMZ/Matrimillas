package ar.uba.fi.ingsoft1.product_example.schemas.task;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record TaskSubmissionCreateDTO(
        @Size(max = 1000, message = "Comment cannot exceed 1000 characters") String comment,
        @NotNull(message = "Evidence is required") @Valid TaskEvidenceDTO evidence) {}
