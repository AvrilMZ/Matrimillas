package ar.uba.fi.ingsoft1.product_example.schemas.movement;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "PointExpirationDTO", description = "Points that will expire on a given date")
public record PointExpirationDTO(
        @Schema(description = "Date and time when the points expire", example = "2026-12-31T00:00:00")
                LocalDateTime expiresAt,
        @Schema(description = "Points that expire on that date", example = "15.0") double amount) {}
