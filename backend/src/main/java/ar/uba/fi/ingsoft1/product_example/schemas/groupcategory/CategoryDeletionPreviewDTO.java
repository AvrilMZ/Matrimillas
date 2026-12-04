package ar.uba.fi.ingsoft1.product_example.schemas.groupcategory;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "CategoryDeletionPreviewDTO",
        description = "What would happen to the tasks of a category if it were deleted")
public record CategoryDeletionPreviewDTO(
        @Schema(
                        example = "3",
                        description = "Active or pending review tasks that would be moved to \"Sin categoria\"",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                long openTasks) {}
