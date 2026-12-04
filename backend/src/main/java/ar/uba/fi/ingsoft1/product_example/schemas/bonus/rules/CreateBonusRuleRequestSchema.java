package ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * OpenAPI-only contract for the polymorphic {@link CreateBonusRuleRequest}.
 *
 * <p>Delegating the OpenAPI representation to this type avoids mixing {@code oneOf} on the parent with
 * the {@code allOf} inheritance Springdoc adds to the concrete request subtypes.
 */
@Schema(
        name = "CreateBonusRuleRequest",
        description = "Request for creating a bonus rule",
        oneOf = {
            CreateBirthdayRuleDTO.class,
            CreateComboRuleDTO.class,
            CreateDateRuleDTO.class,
            CreateWeekendRuleDTO.class
        },
        discriminatorProperty = "type",
        discriminatorMapping = {
            @DiscriminatorMapping(value = ComboRule.RULE_NAME, schema = CreateComboRuleDTO.class),
            @DiscriminatorMapping(value = BirthdayRule.RULE_NAME, schema = CreateBirthdayRuleDTO.class),
            @DiscriminatorMapping(value = DateRule.RULE_NAME, schema = CreateDateRuleDTO.class),
            @DiscriminatorMapping(value = WeekendRule.RULE_NAME, schema = CreateWeekendRuleDTO.class)
        })
public interface CreateBonusRuleRequestSchema {}
