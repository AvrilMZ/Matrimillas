package ar.uba.fi.ingsoft1.product_example.model.bonus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "System condition or temporal context trigger for the bonus rule")
public enum BonusConditionType {
    @Schema(description = "Applies if submission occurs on a weekend (Saturday or Sunday)")
    WEEKEND,

    @Schema(description = "Applies if submission occurs on the member's birthday")
    BIRTHDAY,

    @Schema(description = "Applies within a specific date range")
    DATE_RANGE,
    COMBO;
}
