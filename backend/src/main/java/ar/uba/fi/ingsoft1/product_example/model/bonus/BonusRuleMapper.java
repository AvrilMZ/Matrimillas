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

        return switch (rule) {
            case BirthdayRule birthdayRule -> toDto(birthdayRule);
            case ComboRule comboRule -> toDto(comboRule);
            case DateRule dateRule -> toDto(dateRule);
            case WeekendRule weekendRule -> toDto(weekendRule);
        };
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
