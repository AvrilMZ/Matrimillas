package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "GroupDTO", description = "Group returned by the groups API")
public record GroupDTO(
        @Schema(description = "Unique identifier of the group", example = "1", minimum = "1") long id,
        @Schema(
                        example = "Group 1",
                        description = "Alphanumeric display name between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64,
                        pattern = ValidationPatterns.ALPHANUMERIC)
                String name,
        @Schema(description = "Maximum points a member of the group can owe", example = "50", minimum = "0")
                int debtLimit,
        @Schema(
                        description =
                                "Number of days earned points remain valid; null means the application's default points validity (app.points.validity) applies",
                        example = "30",
                        minimum = "1",
                        nullable = true)
                Integer pointsValidityDays) {
    public GroupDTO(Group group) {
        this(group.getId(), group.getName(), group.getDebtLimit(), group.getPointsValidityDays());
    }
}
