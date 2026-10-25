package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.Periodicity;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateComboRuleDTO(
        @Schema(
                        description = "Type of the combo rule",
                        example = ComboRule.RULE_NAME,
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {ComboRule.RULE_NAME})
                String type,
        @NotNull(message = "Periodicity is required") Periodicity periodicity,
        @Min(value = 1, message = "Tasks completed must be at least 1") long tasksCompleted,
        @NotNull(message = "Task category is required") String taskCategory,
        @NotNull(message = "Value is required") @Positive(message = "Value must be positive") Double value,
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
                @NotBlank(message = "Rule name cannot be blank")
                String name,
        @Schema(description = "Mathematical operation (SUM or PRODUCT)", example = "PRODUCT")
                @NotNull(message = "Action type is required")
                BonusAction action)
        implements CreateBonusRuleRequest {}
