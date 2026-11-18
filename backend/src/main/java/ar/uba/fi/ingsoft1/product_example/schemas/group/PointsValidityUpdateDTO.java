package ar.uba.fi.ingsoft1.product_example.schemas.group;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;

@Schema(name = "PointsValidityUpdateDTO", description = "Number of days earned points remain valid in a group")
public record PointsValidityUpdateDTO(
        @Schema(
                        example = "30",
                        description =
                                "Days earned points remain valid; null means the application's default points validity (app.points.validity) applies",
                        minimum = "1",
                        nullable = true)
                @Min(value = 1, message = "Points validity must be at least 1 day")
                Integer pointsValidityDays) {}
