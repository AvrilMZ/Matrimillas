package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record TaskEvidenceDTO(
        @NotNull(message = "Evidence type is required") EvidenceType type,
        @NotBlank(message = "Evidence URL cannot be empty") String url) {}
