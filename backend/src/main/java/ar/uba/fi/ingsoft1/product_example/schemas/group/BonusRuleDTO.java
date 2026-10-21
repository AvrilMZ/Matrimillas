package ar.uba.fi.ingsoft1.product_example.schemas.group;

import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;

@Schema(description = "Details of a registered group bonus rule")
public record BonusRuleDTO(
        @Schema(description = "Unique identifier of the bonus rule", example = "10") Long id,
        @Schema(description = "Identifier of the group the rule belongs to", example = "1") Long groupId,
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points") String name,
        @Schema(description = "Trigger condition configured", example = "WEEKEND") BonusConditionType conditionType,
        @Schema(description = "Start date for date range condition", example = "2026-10-01") LocalDate startDate,
        @Schema(description = "End date for date range condition", example = "2026-10-31") LocalDate endDate,
        @Schema(description = "Mathematical operation applied", example = "PRODUCT") BonusAction action,
        @Schema(description = "Value or multiplier applied", example = "2") Double value,
        @Schema(description = "Indicates whether the rule is currently active for the group", example = "true")
                Boolean active) {}
