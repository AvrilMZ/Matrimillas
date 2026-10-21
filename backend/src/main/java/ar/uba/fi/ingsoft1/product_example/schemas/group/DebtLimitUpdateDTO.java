package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

@Schema(name = "DebtLimitUpdateDTO", description = "Maximum number of points a group member can owe")
public record DebtLimitUpdateDTO(
        @Schema(example = "50", description = "Maximum points a member can owe", minimum = "0")
                @NotNull(message = "Debt limit is required")
                @PositiveOrZero(message = "Debt limit must be zero or positive")
                Integer debtLimit) {}
