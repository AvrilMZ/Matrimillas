package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleMapper;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleRepository;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BonusRuleService {

    private final BonusRuleRepository bonusRuleRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final BonusRuleMapper bonusRuleMapper;

    public List<BonusRuleDTO> getBonusRulesByGroup(long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        verifyGroupExists(groupId);
        verifyUserIsMember(groupId, username);

        return bonusRuleRepository.findAllByGroupIdAndActiveTrue(groupId).stream()
                .map(bonusRuleMapper::toDto)
                .toList();
    }

    @Transactional
    public BonusRuleDTO createBonusRule(long groupId, BonusRuleCreateDTO data, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));

        verifyUserIsAdmin(groupId, username);

        validateDateRangeIfNeeded(data);

        BonusRule entity = bonusRuleMapper.toEntity(data);
        entity.setGroup(group);

        BonusRule savedEntity = bonusRuleRepository.save(entity);
        return bonusRuleMapper.toDto(savedEntity);
    }

    @Transactional
    public void deleteBonusRule(long groupId, long ruleId, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        verifyGroupExists(groupId);
        verifyUserIsAdmin(groupId, username);

        BonusRule rule = bonusRuleRepository
                .findByIdAndGroupId(ruleId, groupId)
                .orElseThrow(() -> new IllegalArgumentException("Bonus rule not found with ID: " + ruleId));

        rule.setActive(false);
        bonusRuleRepository.save(rule);
    }

    private void verifyGroupExists(long groupId) throws GroupNotFoundException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
    }

    private void verifyUserIsMember(long groupId, String username) throws MissingPermissionsException {
        if (!groupMemberRepository.existsByGroupIdAndUsername(groupId, username)) {
            throw new MissingPermissionsException("User is not a member of group " + groupId);
        }
    }

    private void verifyUserIsAdmin(long groupId, String username) throws MissingPermissionsException {
        GroupMember member = groupMemberRepository
                .findByGroupIdAndUsername(groupId, username)
                .orElseThrow(() -> new MissingPermissionsException("User is not a member of group " + groupId));

        if (member.getRole() != GroupRole.ADMIN) {
            throw new MissingPermissionsException("User does not have admin permissions in group " + groupId);
        }
    }

    private void validateDateRangeIfNeeded(BonusRuleCreateDTO data) {
        if (data.conditionType() == BonusConditionType.DATE_RANGE) {
            if (data.startDate() == null || data.endDate() == null) {
                throw new IllegalArgumentException(
                        "Start date and end date are required when conditionType is DATE_RANGE");
            }
            if (data.startDate().isAfter(data.endDate())) {
                throw new IllegalArgumentException("Start date cannot be after end date");
            }
        }
    }
}
