package ar.uba.fi.ingsoft1.product_example.schemas.transfer;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(name = "TransferCreateDTO", description = "Points to transfer to another group member")
public record TransferCreateDTO(
        @Schema(description = "Username of the member who receives the points", example = "johndoe123")
                @NotBlank(message = "Recipient is required")
                String toUsername,
        @Schema(description = "Points to transfer", example = "10", minimum = "1")
                @NotNull(message = "Amount is required")
                @Positive(message = "Amount must be greater than zero")
                Integer amount) {}
