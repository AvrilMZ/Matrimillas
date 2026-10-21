package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleMapper;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleRepository;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class BonusRuleService {

    private final BonusRuleRepository bonusRuleRepository;
    private final GroupRepository groupRepository;
    private final GroupServiceImpl groupService;
    private final BonusRuleMapper bonusRuleMapper;

    @Transactional(readOnly = true)
    public List<BonusRuleDTO> getBonusRules(long groupId, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        verifyGroupExists(groupId);
        groupService.requireMember(groupId, username);

        return bonusRuleRepository.findAllByGroupIdAndActiveTrue(groupId).stream()
                .map(bonusRuleMapper::toDto)
                .toList();
    }

    public BonusRuleDTO createBonusRule(long groupId, BonusRuleCreateDTO dto, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        verifyGroupExists(groupId);
        groupService.requireAdmin(groupId, username);

        if (!dto.action().isValidValue(dto.value())) {
            throw new IllegalArgumentException("Invalid value for the selected action: " + dto.value());
        }

        if (dto.conditionType() == BonusConditionType.DATE_RANGE) {
            if (dto.startDate() == null
                    || dto.endDate() == null
                    || dto.startDate().isAfter(dto.endDate())) {
                throw new IllegalArgumentException("Invalid date range for bonus rule");
            }
        }

        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));

        BonusRule entity = bonusRuleMapper.toEntity(dto);
        entity.setGroup(group);

        BonusRule saved = bonusRuleRepository.save(entity);
        return bonusRuleMapper.toDto(saved);
    }

    public void deleteBonusRule(long groupId, long ruleId, String username)
            throws NoSuchEntityException, MissingPermissionsException {
        verifyGroupExists(groupId);
        groupService.requireAdmin(groupId, username);

        BonusRule rule = bonusRuleRepository
                .findByIdAndGroupId(ruleId, groupId)
                .orElseThrow(() -> new NoSuchEntityException("Bonus rule not found: " + ruleId));

        rule.setActive(false);
        bonusRuleRepository.save(rule);
    }

    private void verifyGroupExists(long groupId) throws GroupNotFoundException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
    }
}
