package ar.uba.fi.ingsoft1.product_example.schemas.reward;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Available reward of a group that a member can get by spending points")
public record RewardDTO(
        @Schema(description = "Unique identifier of the reward", example = "1") Long id,
        @Schema(description = "Identifier of the group the reward belongs to", example = "1") Long groupId,
        @Schema(description = "Name of the reward", example = "Go out with friends") String name,
        @Schema(description = "Cost in points of the reward", example = "50") Integer cost) {}
