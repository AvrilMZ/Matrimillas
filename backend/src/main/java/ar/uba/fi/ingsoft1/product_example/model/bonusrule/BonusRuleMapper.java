package ar.uba.fi.ingsoft1.product_example.model.bonusrule;

import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import org.springframework.stereotype.Component;

@Component
public class BonusRuleMapper {

    public BonusRule toEntity(BonusRuleCreateDTO dto) {
        return BonusRule.builder()
                .name(dto.name())
                .action(dto.action())
                .factor(dto.factor())
                .conditionType(dto.conditionType())
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .active(true)
                .build();
    }

    public BonusRuleDTO toDto(BonusRule entity) {
        return new BonusRuleDTO(
                entity.getId(),
                entity.getName(),
                entity.getAction(),
                entity.getFactor(),
                entity.getConditionType(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getActive()
        );
    }
}
