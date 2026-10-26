package ar.uba.fi.ingsoft1.product_example.schemas.reward;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Data required to create a reward for a group")
public record RewardCreateDTO(
        @Schema(description = "Descriptive name of the reward", example = "Go out with friends")
                @NotBlank(message = "Reward name cannot be blank")
                String name,
        @Schema(description = "Positive cost of the reward", example = "50")
                @NotNull(message = "Cost is required")
                @Positive(message = "Cost must be positive")
                Integer cost) {}
