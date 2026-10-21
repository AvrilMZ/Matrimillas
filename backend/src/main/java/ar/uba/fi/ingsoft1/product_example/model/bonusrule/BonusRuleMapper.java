package ar.uba.fi.ingsoft1.product_example.model.bonusrule;

import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import org.springframework.stereotype.Component;

@Component
public class BonusRuleMapper {

    public BonusRule toEntity(BonusRuleCreateDTO dto) {
        return BonusRule.builder()
                .name(dto.name())
                .conditionType(dto.conditionType())
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .action(dto.action())
                .value(dto.value())
                .active(true)
                .build();
    }

    public BonusRuleDTO toDto(BonusRule entity) {
        Long groupId = entity.getGroup() != null ? entity.getGroup().getId() : null;
        return new BonusRuleDTO(
                entity.getId(),
                groupId,
                entity.getName(),
                entity.getConditionType(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getAction(),
                entity.getValue(),
                entity.getActive());
    }
}
