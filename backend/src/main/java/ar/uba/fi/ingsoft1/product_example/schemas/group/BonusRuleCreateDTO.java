package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.LocalDate;

@Schema(description = "Data required to create a bonus rule for a group")
public record BonusRuleCreateDTO(
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
                @NotBlank(message = "Rule name cannot be blank")
                String name,
        @Schema(description = "Mathematical operation (SUM or PRODUCT)", example = "PRODUCT")
                @NotNull(message = "Action type is required")
                BonusAction action,
        @Schema(description = "Positive integer value or multiplier", example = "2")
                @NotNull(message = "Factor is required")
                @Positive(message = "Factor must be a positive integer")
                Integer factor,
        @Schema(description = "Trigger condition for the bonus rule", example = "WEEKEND")
                @NotNull(message = "Condition type is required")
                BonusConditionType conditionType,
        @Schema(description = "Start date (required if conditionType is DATE_RANGE)", example = "2026-10-01")
                LocalDate startDate,
        @Schema(description = "End date (required if conditionType is DATE_RANGE)", example = "2026-10-31")
                LocalDate endDate) {}
