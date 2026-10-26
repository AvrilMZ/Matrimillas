package ar.uba.fi.ingsoft1.product_example.model.bonus;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.ComboRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.DateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.WeekendRuleDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING)
public interface BonusRuleMapper {

    default BonusRuleDTO toDto(BonusRule rule) {
        if (rule == null) {
            return null;
        }

        return rule.accept(new BonusRule.Visitor<>() {
            @Override
            public BonusRuleDTO visit(BirthdayRule rule) {
                return toDto(rule);
            }

            @Override
            public BonusRuleDTO visit(ComboRule rule) {
                return toDto(rule);
            }

            @Override
            public BonusRuleDTO visit(DateRule rule) {
                return toDto(rule);
            }

            @Override
            public BonusRuleDTO visit(WeekendRule rule) {
                return toDto(rule);
            }
        });
    }

    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "type", source = "ruleName")
    BirthdayRuleDTO toDto(BirthdayRule rule);

    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "type", source = "ruleName")
    @Mapping(target = "taskCategory", source = "groupCategory.name")
    ComboRuleDTO toDto(ComboRule rule);

    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "type", source = "ruleName")
    DateRuleDTO toDto(DateRule rule);

    @Mapping(target = "groupId", source = "group.id")
    @Mapping(target = "type", source = "ruleName")
    WeekendRuleDTO toDto(WeekendRule rule);
}
