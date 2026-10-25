package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = CreateComboRuleDTO.class, name = ComboRule.RULE_NAME),
    @JsonSubTypes.Type(value = CreateBirthdayRuleDTO.class, name = BirthdayRule.RULE_NAME),
    @JsonSubTypes.Type(value = CreateDateRuleDTO.class, name = DateRule.RULE_NAME)
})
@Schema(implementation = CreateBonusRuleRequestSchema.class)
public sealed interface CreateBonusRuleRequest permits CreateBirthdayRuleDTO, CreateComboRuleDTO, CreateDateRuleDTO {}
