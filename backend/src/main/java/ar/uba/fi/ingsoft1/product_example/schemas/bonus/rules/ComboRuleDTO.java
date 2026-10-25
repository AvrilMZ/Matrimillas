package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.Periodicity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

@Schema(description = "Bonus rule that rewards completing a combination of tasks")
public record ComboRuleDTO(
        @Schema(description = "Unique identifier of the bonus rule", example = "10") Long id,
        @Schema(description = "Identifier of the group the rule belongs to", example = "1") Long groupId,
        @Schema(
                        description = "Concrete type of the bonus rule",
                        example = ComboRule.RULE_NAME,
                        allowableValues = {ComboRule.RULE_NAME})
                String type,
        @NotNull(message = "Task category must not be null")
                @Schema(description = "The category to which the combo applies", example = "Chores")
                String taskCategory,
        @Min(value = 1, message = "Tasks completed must be at least 1") long tasksCompleted,
        @Schema(description = "Descriptive name of the rule", example = "Weekly Combo") String name,
        @Schema(description = "Mathematical operation applied", example = "PRODUCT") BonusAction action,
        @Schema(description = "Value or multiplier applied", example = "2") Double value,
        @Schema(description = "Indicates whether the rule is currently active for the group", example = "true")
                Boolean active,
        @Schema(description = "Period after which the combo progress is reset", example = "WEEKLY")
                Periodicity resetPeriodicity)
        implements BonusRuleDTO {}
