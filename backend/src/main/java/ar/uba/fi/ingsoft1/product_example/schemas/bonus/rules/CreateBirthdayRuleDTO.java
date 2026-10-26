package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CreateBirthdayRuleDTO(
        @Schema(
                        description = "Type of the birthday rule",
                        example = BirthdayRule.RULE_NAME,
                        requiredMode = Schema.RequiredMode.REQUIRED,
                        allowableValues = {BirthdayRule.RULE_NAME})
                String type,
        @Schema(description = "Mathematical operation (SUM or PRODUCT)", example = "PRODUCT")
                @NotNull(message = "Action type is required")
                BonusAction action,
        @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
                @NotBlank(message = "Rule name cannot be blank")
                String name,
        @NotNull(message = "Value is required") @Positive(message = "Value must be positive") Double value)
        implements CreateBonusRuleRequest {
    @Override
    public <R> R accept(Visitor<R> visitor) throws Exception {
        return visitor.visit(this);
    }
}
