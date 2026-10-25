package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * OpenAPI-only contract for the polymorphic {@link BonusRuleDTO}.
 *
 * <p>Springdoc otherwise combines interface inheritance with {@code allOf} when the parent declares
 * {@code oneOf}, producing a circular schema. Delegating the OpenAPI representation to this type keeps the
 * subtype schemas standalone while exposing the parent as a {@code oneOf}.
 */
@Schema(
        name = "BonusRuleDTO",
        description = "Details of a registered group bonus rule",
        oneOf = {BirthdayRuleDTO.class, ComboRuleDTO.class, DateRuleDTO.class, WeekendRuleDTO.class},
        discriminatorProperty = "type",
        discriminatorMapping = {
            @DiscriminatorMapping(value = BirthdayRule.RULE_NAME, schema = BirthdayRuleDTO.class),
            @DiscriminatorMapping(value = ComboRule.RULE_NAME, schema = ComboRuleDTO.class),
            @DiscriminatorMapping(value = DateRule.RULE_NAME, schema = DateRuleDTO.class),
            @DiscriminatorMapping(value = WeekendRule.RULE_NAME, schema = WeekendRuleDTO.class)
        })
public interface BonusRuleDTOSchema {}
