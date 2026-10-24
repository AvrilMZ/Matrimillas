package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "LeaderboardEntryDTO", description = "Ranking of the users by points awarded in a group")
public record LeaderboardEntryDTO(
        @Schema(description = "Position in the group leaderboard", example = "1", minimum = "1") int position,
        @Schema(description = "Display name of the group member", example = "Ezequiel") String displayName,
        @Schema(description = "Total points awarded to the member in this group", example = "120.5") double points,
        @Schema(description = "Whether this entry belongs to the authenticated user", example = "true")
                boolean currentUser) {}
