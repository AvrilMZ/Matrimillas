package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Request for creating a combo rule. Combo progress always resets weekly.")
public record CreateComboRuleDTO(
        @Schema(
                        description = "Type of the combo rule",
                        example = ComboRule.RULE_NAME,
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {ComboRule.RULE_NAME})
                String type,
        @Schema(
                        description = "Tasks required in the current week; progress resets weekly",
                        example = "3",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                @NotNull(message = "Required tasks are required")
                @Min(value = 2, message = "Required tasks must be at least 2")
                Long requiredTasks,
        @NotNull(message = "Task category is required") String taskCategory,
        @NotNull(message = "Value is required") @Positive(message = "Value must be positive") Double value,
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
                @NotBlank(message = "Rule name cannot be blank")
                String name,
        @Schema(description = "Mathematical operation (SUM or PRODUCT)", example = "PRODUCT")
                @NotNull(message = "Action type is required")
                BonusAction action)
        implements CreateBonusRuleRequest {

    @Override
    public <R> R accept(Visitor<R> visitor) throws Exception {
        return visitor.visit(this);
    }
}
