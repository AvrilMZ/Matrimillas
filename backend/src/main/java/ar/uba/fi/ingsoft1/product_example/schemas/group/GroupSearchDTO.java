package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Optional;

@Schema(name = "GroupSearchDTO", description = "Optional filters for searching groups")
public record GroupSearchDTO(
        @Schema(description = "Text contained in the group name, matched case-insensitively", example = "Group")
                Optional<String> name) {}
