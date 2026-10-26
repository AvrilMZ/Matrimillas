package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.*;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import io.swagger.v3.oas.annotations.media.Schema;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
    @JsonSubTypes.Type(value = CreateComboRuleDTO.class, name = ComboRule.RULE_NAME),
    @JsonSubTypes.Type(value = CreateBirthdayRuleDTO.class, name = BirthdayRule.RULE_NAME),
    @JsonSubTypes.Type(value = CreateDateRuleDTO.class, name = DateRule.RULE_NAME),
    @JsonSubTypes.Type(value = CreateWeekendRuleDTO.class, name = WeekendRule.RULE_NAME)
})
@Schema(implementation = CreateBonusRuleRequestSchema.class)
public sealed interface CreateBonusRuleRequest
        permits CreateBirthdayRuleDTO, CreateComboRuleDTO, CreateDateRuleDTO, CreateWeekendRuleDTO {
    interface Visitor<R> {
        R visit(CreateBirthdayRuleDTO dto) throws Exception;

        R visit(CreateComboRuleDTO dto) throws Exception;

        R visit(CreateDateRuleDTO dto) throws Exception;

        R visit(CreateWeekendRuleDTO dto) throws Exception;
    }

    <R> R accept(Visitor<R> visitor) throws Exception;
}
