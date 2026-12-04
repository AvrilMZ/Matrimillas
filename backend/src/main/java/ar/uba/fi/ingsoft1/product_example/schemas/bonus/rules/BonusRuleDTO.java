package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true)
@JsonSubTypes({
    @JsonSubTypes.Type(value = BirthdayRuleDTO.class, name = BirthdayRule.RULE_NAME),
    @JsonSubTypes.Type(value = ComboRuleDTO.class, name = ComboRule.RULE_NAME),
    @JsonSubTypes.Type(value = DateRuleDTO.class, name = DateRule.RULE_NAME),
    @JsonSubTypes.Type(value = WeekendRuleDTO.class, name = WeekendRule.RULE_NAME)
})
@Schema(implementation = BonusRuleDTOSchema.class)
public sealed interface BonusRuleDTO permits BirthdayRuleDTO, ComboRuleDTO, DateRuleDTO, WeekendRuleDTO {

    @Schema(description = "Unique identifier of the bonus rule", example = "10")
    Long id();

    @Schema(description = "Identifier of the group the rule belongs to", example = "1")
    Long groupId();

    @Schema(description = "Concrete type of the bonus rule", example = BirthdayRule.RULE_NAME)
    String type();

    @Schema(description = "Descriptive name of the rule", example = "Weekend Double Points")
    String name();

    @Schema(description = "Mathematical operation applied", example = "PRODUCT")
    BonusAction action();

    @Schema(description = "Value or multiplier applied", example = "2")
    Double value();

    @Schema(description = "Indicates whether the rule is currently active for the group", example = "true")
    Boolean active();
}
