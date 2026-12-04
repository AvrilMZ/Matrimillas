package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "GroupLeavePreviewDTO", description = "Points the authenticated user would lose when leaving a group")
public record GroupLeavePreviewDTO(
        @Schema(
                        description = "Current points the member has in the group",
                        example = "30.0",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                double groupBalance) {}
