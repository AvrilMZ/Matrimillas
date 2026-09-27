package ar.uba.fi.ingsoft1.product_example.schemas;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "ValidationError")
public record ValidationError(
        @Schema(description = "Name of the invalid request field")
        String field,
        @Schema(description = "Reason why the field is invalid")
        String reason
) {
}
