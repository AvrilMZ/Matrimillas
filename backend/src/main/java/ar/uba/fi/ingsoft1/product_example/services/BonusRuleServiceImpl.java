package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusRuleMapper;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateBirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateBonusRuleRequest;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateComboRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateDateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateWeekendRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.BonusRuleRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class BonusRuleServiceImpl implements BonusRuleService {

    private final BonusRuleRepository bonusRuleRepository;
    private final GroupRepository groupRepository;
    private final GroupServiceImpl groupService;
    private final BonusRuleMapper bonusRuleMapper;

    @Transactional(readOnly = true)
    public List<BonusRuleDTO> getBonusRules(long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        verifyGroupExists(groupId);
        groupService.requireMember(groupId, userId);

        return bonusRuleRepository.findAllByGroupIdAndActiveTrue(groupId).stream()
                .map(bonusRuleMapper::toDto)
                .toList();
    }

    @Override
    public BonusRuleDTO createBonusRule(long groupId, CreateBonusRuleRequest dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {

        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireAdmin(groupId, userId);

        var newRule =
                switch (dto) {
                    case CreateBirthdayRuleDTO birthdayRuleDTO -> createBirthdayRule(group, birthdayRuleDTO);
                    case CreateComboRuleDTO comboRuleDTO -> createComboRule(group, comboRuleDTO);
                    case CreateDateRuleDTO dateRuleDTO -> createDateRule(group, dateRuleDTO);
                    case CreateWeekendRuleDTO weekendRuleDTO -> createWeekendRule(group, weekendRuleDTO);
                };

        BonusRule saved = bonusRuleRepository.save(newRule);
        return bonusRuleMapper.toDto(saved);
    }

    private BirthdayRule createBirthdayRule(Group group, CreateBirthdayRuleDTO dto) {
        return new BirthdayRule(group, dto.name(), dto.action(), dto.value());
    }

    private ComboRule createComboRule(Group group, CreateComboRuleDTO dto) throws NoSuchEntityException {
        var category = group.getCategories().stream()
                .filter(cat -> cat.getName().equals(dto.taskCategory()))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException("No such category"));
        return new ComboRule(
                group, dto.name(), category, dto.action(), dto.value(), dto.periodicity(), dto.tasksCompleted());
    }

    private DateRule createDateRule(Group group, CreateDateRuleDTO dto) {
        return new DateRule(group, dto.name(), dto.action(), dto.value(), dto.rangeStart(), dto.rangeEnd());
    }

    private WeekendRule createWeekendRule(Group group, CreateWeekendRuleDTO dto) {
        return new WeekendRule(group, dto.name(), dto.action(), dto.value());
    }

    @Override
    public void deleteBonusRule(long groupId, long ruleId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        verifyGroupExists(groupId);
        groupService.requireAdmin(groupId, userId);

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
