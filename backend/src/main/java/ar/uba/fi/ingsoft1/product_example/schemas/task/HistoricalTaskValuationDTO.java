package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.valuation.HistoricalTaskValuation;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;

public record HistoricalTaskValuationDTO(
        @Schema(description = "The time when the task was valued", format = "date-time") @NotBlank Instant timestamp,
        @Schema(example = "2", minimum = "1", description = "Value of the task")
                @Min(value = 0, message = "Value must be positive")
                @NotBlank
                double value) {

    public HistoricalTaskValuationDTO(HistoricalTaskValuation entity) {
        this(entity.getClosingTime(), entity.getValue());
    }
}
