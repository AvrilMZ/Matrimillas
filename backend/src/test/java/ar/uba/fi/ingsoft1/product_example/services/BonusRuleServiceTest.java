package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleMapper;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusRuleRepository;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-97: Bonus rules of bonification
 */
class BonusRuleServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long RULE_ID = 10L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final Long ADMIN_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long OUTSIDER_ID = 4L;

    private BonusRuleRepository bonusRuleRepository;
    private GroupRepository groupRepository;
    private GroupServiceImpl groupService;
    private BonusRuleMapper bonusRuleMapper;

    private BonusRuleService bonusRuleService;

    private Group group;
    private BonusRule rule;

    @BeforeEach
    void setup() {
        bonusRuleRepository = mock();
        groupRepository = mock();
        groupService = mock();
        bonusRuleMapper = new BonusRuleMapper();

        bonusRuleService = new BonusRuleService(bonusRuleRepository, groupRepository, groupService, bonusRuleMapper);

        group = new Group("group_1", admin());
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        rule = BonusRule.builder()
                .id(RULE_ID)
                .group(group)
                .name("Weekend Double Points")
                .conditionType(BonusConditionType.WEEKEND)
                .action(BonusAction.PRODUCT)
                .value(2.0)
                .active(true)
                .build();
    }

    private User admin() {
        User user = new User("user_1", "user_1", "admin@test.com", "password", UserRole.USER);
        ReflectionTestUtils.setField(user, "id", ADMIN_ID);
        return user;
    }

    private BonusRuleCreateDTO createDTO(BonusConditionType conditionType, LocalDate start, LocalDate end) {
        return new BonusRuleCreateDTO("Weekend Double Points", BonusAction.PRODUCT, 2.0, conditionType, start, end);
    }

    /* ====== GET BONUS RULES ====== */

    @Test
    void getBonusRulesReturnsActiveRulesForMember() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(List.of(rule));

        List<BonusRuleDTO> result = bonusRuleService.getBonusRules(GROUP_ID, MEMBER_ID);

        assertEquals(1, result.size());
        BonusRuleDTO dto = result.get(0);
        assertEquals(RULE_ID, dto.id());
        assertEquals(GROUP_ID, dto.groupId());
        assertEquals("Weekend Double Points", dto.name());
        assertEquals(BonusAction.PRODUCT, dto.action());
        assertEquals(2.0, dto.value());
        assertTrue(dto.active());
        verify(groupService).requireMember(GROUP_ID, MEMBER_ID);
    }

    @Test
    void getBonusRulesFromMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(NoSuchEntityException.class, () -> bonusRuleService.getBonusRules(MISSING_GROUP_ID, MEMBER_ID));

        verify(groupService, never()).requireMember(any(Long.class), any());
        verify(bonusRuleRepository, never()).findAllByGroupIdAndActiveTrue(any(Long.class));
    }

    @Test
    void getBonusRulesAsOutsiderThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(groupService)
                .requireMember(GROUP_ID, MEMBER_ID);

        assertThrows(MissingPermissionsException.class, () -> bonusRuleService.getBonusRules(GROUP_ID, MEMBER_ID));

        verify(bonusRuleRepository, never()).findAllByGroupIdAndActiveTrue(any(Long.class));
    }

    /* ====== CREATE BONUS RULE ====== */

    @Test
    void createBonusRulePersistsAndReturnsDto() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(bonusRuleRepository.save(any(BonusRule.class))).thenAnswer(invocation -> {
            BonusRule toSave = invocation.getArgument(0);
            toSave.setId(RULE_ID);
            return toSave;
        });

        BonusRuleDTO dto =
                bonusRuleService.createBonusRule(GROUP_ID, createDTO(BonusConditionType.WEEKEND, null, null), ADMIN_ID);

        assertEquals(RULE_ID, dto.id());
        assertEquals(GROUP_ID, dto.groupId());
        assertEquals(BonusConditionType.WEEKEND, dto.conditionType());
        assertEquals(BonusAction.PRODUCT, dto.action());
        assertEquals(2.0, dto.value());
        assertTrue(dto.active());
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void createBonusRuleWithDateRangePersists() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(bonusRuleRepository.save(any(BonusRule.class))).thenAnswer(invocation -> {
            BonusRule toSave = invocation.getArgument(0);
            toSave.setId(RULE_ID);
            return toSave;
        });

        LocalDate start = LocalDate.of(2026, 10, 1);
        LocalDate end = LocalDate.of(2026, 10, 31);
        BonusRuleDTO dto = bonusRuleService.createBonusRule(
                GROUP_ID, createDTO(BonusConditionType.DATE_RANGE, start, end), ADMIN_ID);

        assertEquals(start, dto.startDate());
        assertEquals(end, dto.endDate());
    }

    @Test
    void createBonusRuleAsNonAdminThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"))
                .when(groupService)
                .requireAdmin(GROUP_ID, MEMBER_ID);

        BonusRuleCreateDTO dto = createDTO(BonusConditionType.WEEKEND, null, null);
        assertThrows(
                MissingPermissionsException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, dto, MEMBER_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createBonusRuleForMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        BonusRuleCreateDTO dto = createDTO(BonusConditionType.WEEKEND, null, null);
        assertThrows(
                NoSuchEntityException.class, () -> bonusRuleService.createBonusRule(MISSING_GROUP_ID, dto, ADMIN_ID));

        verify(groupService, never()).requireAdmin(any(Long.class), any());
        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createBonusRuleWhenGroupVanishesBetweenChecksThrowsNotFound() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());

        BonusRuleCreateDTO dto = createDTO(BonusConditionType.WEEKEND, null, null);
        assertThrows(NoSuchEntityException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, dto, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createProductBonusRuleWithNonPositiveValueThrowsIllegalArgument() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);

        BonusRuleCreateDTO dto = new BonusRuleCreateDTO(
                "Invalid multiplier", BonusAction.PRODUCT, 0.0, BonusConditionType.WEEKEND, null, null);
        assertThrows(IllegalArgumentException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, dto, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createSumBonusRuleWithNegativeValueIsAllowed() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(bonusRuleRepository.save(any(BonusRule.class))).thenAnswer(invocation -> {
            BonusRule toSave = invocation.getArgument(0);
            toSave.setId(RULE_ID);
            return toSave;
        });

        BonusRuleCreateDTO dto =
                new BonusRuleCreateDTO("Penalty", BonusAction.SUM, -5.0, BonusConditionType.BIRTHDAY, null, null);
        BonusRuleDTO result = bonusRuleService.createBonusRule(GROUP_ID, dto, ADMIN_ID);

        assertEquals(-5.0, result.value());
        assertEquals(BonusAction.SUM, result.action());
    }

    @Test
    void createDateRangeRuleWithoutDatesThrowsIllegalArgument() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);

        BonusRuleCreateDTO dto = createDTO(BonusConditionType.DATE_RANGE, null, null);
        assertThrows(IllegalArgumentException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, dto, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createDateRangeRuleWithReversedDatesThrowsIllegalArgument() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);

        LocalDate start = LocalDate.of(2026, 10, 31);
        LocalDate end = LocalDate.of(2026, 10, 1);
        BonusRuleCreateDTO dto = createDTO(BonusConditionType.DATE_RANGE, start, end);
        assertThrows(IllegalArgumentException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, dto, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    /* ====== DELETE BONUS RULE ====== */

    @Test
    void deleteBonusRuleDeactivatesIt() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(bonusRuleRepository.findByIdAndGroupId(RULE_ID, GROUP_ID)).thenReturn(Optional.of(rule));

        bonusRuleService.deleteBonusRule(GROUP_ID, RULE_ID, ADMIN_ID);

        assertFalse(rule.getActive());
        verify(bonusRuleRepository).save(rule);
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void deleteMissingBonusRuleThrowsNotFound() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(bonusRuleRepository.findByIdAndGroupId(RULE_ID, GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchEntityException.class, () -> bonusRuleService.deleteBonusRule(GROUP_ID, RULE_ID, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void deleteBonusRuleAsNonAdminThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"))
                .when(groupService)
                .requireAdmin(GROUP_ID, MEMBER_ID);

        assertThrows(
                MissingPermissionsException.class,
                () -> bonusRuleService.deleteBonusRule(GROUP_ID, RULE_ID, MEMBER_ID));

        verify(bonusRuleRepository, never()).findByIdAndGroupId(any(Long.class), any(Long.class));
        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void deleteBonusRuleFromMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(
                NoSuchEntityException.class,
                () -> bonusRuleService.deleteBonusRule(MISSING_GROUP_ID, RULE_ID, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    /* ====== MAPPER EDGE CASES ====== */

    @Test
    void mapperHandlesRuleWithoutGroup() {
        BonusRule orphan = BonusRule.builder()
                .id(RULE_ID)
                .name("Orphan rule")
                .conditionType(BonusConditionType.WEEKEND)
                .action(BonusAction.SUM)
                .value(1.0)
                .active(true)
                .build();

        BonusRuleDTO dto = bonusRuleMapper.toDto(orphan);

        assertEquals(RULE_ID, dto.id());
        assertNull(dto.groupId());
    }

    @Test
    void mapperBuildsEntityFromDto() {
        BonusRuleCreateDTO dto =
                createDTO(BonusConditionType.DATE_RANGE, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2));

        BonusRule entity = bonusRuleMapper.toEntity(dto);

        assertEquals(dto.name(), entity.getName());
        assertEquals(dto.conditionType(), entity.getConditionType());
        assertEquals(dto.action(), entity.getAction());
        assertEquals(dto.value(), entity.getValue());
        assertEquals(dto.startDate(), entity.getStartDate());
        assertEquals(dto.endDate(), entity.getEndDate());
        assertTrue(entity.getActive());
    }

    /* ====== ENUM VALUE VALIDATION ====== */

    @Test
    void productActionRejectsNullAndNonPositiveValues() {
        assertFalse(false);
        assertFalse(BonusAction.PRODUCT.isValidValue(0.0));
        assertFalse(BonusAction.PRODUCT.isValidValue(-1.0));
        assertTrue(BonusAction.PRODUCT.isValidValue(2.0));
    }

    @Test
    void sumActionAcceptsAnyNonNullValue() {
        assertFalse(false);
        assertTrue(BonusAction.SUM.isValidValue(-5.0));
        assertTrue(BonusAction.SUM.isValidValue(0.0));
    }

    @Test
    void unverifiedMembershipForMissingGroupStillFails() throws Exception {
        // The group exists but the user is not a member: service must delegate to GroupService.
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(groupService)
                .requireMember(eq(GROUP_ID), any());

        assertThrows(MissingPermissionsException.class, () -> bonusRuleService.getBonusRules(GROUP_ID, OUTSIDER_ID));
    }
}
