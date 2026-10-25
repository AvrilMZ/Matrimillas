package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Bonus rule that applies on the member's birthday")
public record BirthdayRuleDTO(
        @Schema(description = "Unique identifier of the bonus rule", example = "10") Long id,
        @Schema(description = "Identifier of the group the rule belongs to", example = "1") Long groupId,
        @Schema(
                        description = "Concrete type of the bonus rule",
                        example = BirthdayRule.RULE_NAME,
                        allowableValues = {BirthdayRule.RULE_NAME})
                String type,
        @Schema(description = "Descriptive name of the rule", example = "Birthday Double Points") String name,
        @Schema(description = "Mathematical operation applied", example = "PRODUCT") BonusAction action,
        @Schema(description = "Value or multiplier applied", example = "2") Double value,
        @Schema(description = "Indicates whether the rule is currently active for the group", example = "true")
                Boolean active)
        implements BonusRuleDTO {}
