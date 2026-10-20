package ar.uba.fi.ingsoft1.product_example.model.bonusrule;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Mathematical operation type to apply on base points")
public enum BonusAction {
    @Schema(description = "Adds a fixed amount of points")
    SUM,

    @Schema(description = "Multiplies base points by a factor")
    PRODUCT
}
