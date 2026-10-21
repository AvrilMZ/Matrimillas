package ar.uba.fi.ingsoft1.product_example.schemas.task;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;

public record TaskValuationDTO(
        @Schema(example = "2", minimum = "1", description = "Value of the task")
                @Min(value = 1, message = "Value must be at least 1")
                int value) {}
