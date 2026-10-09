package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record GroupCreateDTO(
        @Schema(
                        example = "Group 1",
                        description = "Alphanumeric display name between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64,
                        pattern = ValidationPatterns.ALPHANUMERIC)
                @NotBlank(message = "Display name is required")
                @Size(min = 3, max = 64, message = "Display name must be between 3 and 64 characters")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Display name must be alphanumeric")
                @NotBlank
                String name) {}
