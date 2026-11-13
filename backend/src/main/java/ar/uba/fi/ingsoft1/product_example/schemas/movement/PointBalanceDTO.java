package ar.uba.fi.ingsoft1.product_example.schemas.movement;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

@Schema(name = "PointBalanceDTO", description = "Point balance of a group member and its upcoming expirations")
public record PointBalanceDTO(
        @Schema(description = "Current points the member has in the group", example = "30.0") double groupBalance,
        @Schema(description = "Points that expire within the upcoming expiration window", example = "10.0")
                double expiringSoonPoints,
        @Schema(description = "Date and time of the next point expiration", example = "2026-12-31T00:00:00")
                LocalDateTime nextExpirationDate,
        @Schema(description = "Points that expire on the next expiration date", example = "10.0")
                double nextExpirationPoints,
        @Schema(description = "Upcoming expirations grouped by date") List<PointExpirationDTO> upcomingExpirations) {}
