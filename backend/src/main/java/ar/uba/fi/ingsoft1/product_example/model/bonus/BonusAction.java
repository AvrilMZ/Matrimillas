package ar.uba.fi.ingsoft1.product_example.model.bonus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Mathematical operation type to apply on base points")
public enum BonusAction {
    @Schema(description = "Adds a fixed amount of points")
    SUM {
        @Override
        public double apply(double basePoints, double value) {
            return basePoints + value;
        }
    },

    @Schema(description = "Multiplies base points by a factor")
    PRODUCT {
        @Override
        public double apply(double basePoints, double value) {
            return basePoints * value;
        }
    };

    /**
     * Validates that the value is coherent with the operation:
     * SUM accepts any non-null value (including negative penalties),
     * PRODUCT requires a strictly positive multiplier.
     */
    public boolean isValidValue(Double value) {
        if (value == null) {
            return false;
        }
        return this == SUM || value > 0;
    }

    public abstract double apply(double basePoints, double value);
}
