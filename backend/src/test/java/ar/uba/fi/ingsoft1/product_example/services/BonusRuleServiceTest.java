package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusRuleMapper;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.InvalidDateRangeException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.ComboRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateBirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateComboRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateDateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateWeekendRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.DateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.WeekendRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.BonusRuleRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.time.MonthDay;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-97: Bonus rules of bonification
 */
class BonusRuleServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long CATEGORY_ID = 1L;
    private static final Long RULE_ID = 10L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final Long ADMIN_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long OUTSIDER_ID = 4L;

    private BonusRuleRepository bonusRuleRepository;
    private GroupRepository groupRepository;
    private GroupService groupService;
    private BonusRuleMapper bonusRuleMapper;

    private BonusRuleServiceImpl bonusRuleService;

    private Group group;
    private GroupCategory category;

    @BeforeEach
    void setup() {
        bonusRuleRepository = mock();
        groupRepository = mock();
        groupService = mock();
        bonusRuleMapper = Mappers.getMapper(BonusRuleMapper.class);

        bonusRuleService =
                new BonusRuleServiceImpl(bonusRuleRepository, groupRepository, groupService, bonusRuleMapper);

        group = new Group("group_1", admin());
        category = group.addCategory("Chore");
        ReflectionTestUtils.setField(category, "id", CATEGORY_ID);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    private User admin() {
        User user = new User("user_1", "user_1", "admin@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", ADMIN_ID);
        return user;
    }

    private BirthdayRule birthdayRule() {
        BirthdayRule rule = new BirthdayRule(group, "Birthday Double Points", BonusAction.PRODUCT, 2.0);
        ReflectionTestUtils.setField(rule, "id", RULE_ID);
        return rule;
    }

    private ComboRule comboRule() {
        ComboRule rule = new ComboRule(group, "Weekly Combo", category, BonusAction.SUM, 5.0, 3);
        ReflectionTestUtils.setField(rule, "id", RULE_ID + 1);
        return rule;
    }

    private DateRule dateRule() {
        DateRule rule =
                new DateRule(group, "October bonus", BonusAction.SUM, 5.0, MonthDay.of(10, 1), MonthDay.of(10, 31));
        ReflectionTestUtils.setField(rule, "id", RULE_ID + 2);
        return rule;
    }

    private WeekendRule weekendRule() {
        WeekendRule rule = new WeekendRule(group, "Weekend Double Points", BonusAction.PRODUCT, 2.0);
        ReflectionTestUtils.setField(rule, "id", RULE_ID + 3);
        return rule;
    }

    private void mockSaveAssignsId() {
        when(bonusRuleRepository.save(any(BonusRule.class))).thenAnswer(invocation -> {
            BonusRule toSave = invocation.getArgument(0);
            ReflectionTestUtils.setField(toSave, "id", RULE_ID);
            return toSave;
        });
    }

    /* ====== GET BONUS RULES ====== */

    @Test
    void getBonusRulesReturnsActiveRulesForMember() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(bonusRuleRepository.findAllByGroupIdAndActiveTrue(GROUP_ID))
                .thenReturn(List.of(birthdayRule(), comboRule(), dateRule(), weekendRule()));

        List<BonusRuleDTO> result = bonusRuleService.getBonusRules(GROUP_ID, MEMBER_ID);

        assertEquals(4, result.size());

        BonusRuleDTO birthday = result.get(0);
        assertInstanceOf(BirthdayRuleDTO.class, birthday);
        assertEquals(RULE_ID, birthday.id());
        assertEquals(GROUP_ID, birthday.groupId());
        assertEquals(BirthdayRule.RULE_NAME, birthday.type());
        assertEquals("Birthday Double Points", birthday.name());
        assertEquals(BonusAction.PRODUCT, birthday.action());
        assertEquals(2.0, birthday.value());
        assertTrue(birthday.active());

        BonusRuleDTO combo = result.get(1);
        assertInstanceOf(ComboRuleDTO.class, combo);
        assertEquals(ComboRule.RULE_NAME, combo.type());
        assertEquals(3, ((ComboRuleDTO) combo).requiredTasks());
        assertEquals("Chore", ((ComboRuleDTO) combo).taskCategory());

        BonusRuleDTO date = result.get(2);
        assertInstanceOf(DateRuleDTO.class, date);
        assertEquals(DateRule.RULE_NAME, date.type());
        assertEquals(MonthDay.of(10, 1), ((DateRuleDTO) date).rangeStart());
        assertEquals(MonthDay.of(10, 31), ((DateRuleDTO) date).rangeEnd());

        BonusRuleDTO weekend = result.get(3);
        assertInstanceOf(WeekendRuleDTO.class, weekend);
        assertEquals(WeekendRule.RULE_NAME, weekend.type());
        assertEquals("Weekend Double Points", weekend.name());

        verify(groupService).requireMember(GROUP_ID, MEMBER_ID);
    }

    @Test
    void getBonusRulesFromMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(NoSuchEntityException.class, () -> bonusRuleService.getBonusRules(MISSING_GROUP_ID, MEMBER_ID));

        verify(groupService, never()).requireMember(anyLong(), any());
        verify(bonusRuleRepository, never()).findAllByGroupIdAndActiveTrue(anyLong());
    }

    @Test
    void getBonusRulesAsOutsiderThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(groupService)
                .requireMember(GROUP_ID, MEMBER_ID);

        assertThrows(MissingPermissionsException.class, () -> bonusRuleService.getBonusRules(GROUP_ID, MEMBER_ID));

        verify(bonusRuleRepository, never()).findAllByGroupIdAndActiveTrue(anyLong());
    }

    /* ====== CREATE BONUS RULE ====== */

    @Test
    void createBirthdayBonusRulePersistsAndReturnsDto() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        mockSaveAssignsId();

        CreateBirthdayRuleDTO request =
                new CreateBirthdayRuleDTO(BirthdayRule.RULE_NAME, BonusAction.PRODUCT, "Birthday Double Points", 2.0);

        BonusRuleDTO result = bonusRuleService.createBonusRule(GROUP_ID, request, ADMIN_ID);

        assertInstanceOf(BirthdayRuleDTO.class, result);
        assertEquals(RULE_ID, result.id());
        assertEquals(GROUP_ID, result.groupId());
        assertEquals(BirthdayRule.RULE_NAME, result.type());
        assertEquals(BonusAction.PRODUCT, result.action());
        assertEquals(2.0, result.value());
        assertTrue(result.active());

        ArgumentCaptor<BonusRule> savedRule = ArgumentCaptor.forClass(BonusRule.class);
        verify(bonusRuleRepository).save(savedRule.capture());
        assertInstanceOf(BirthdayRule.class, savedRule.getValue());
        assertEquals(group, savedRule.getValue().getGroup());
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void createComboBonusRulePersistsAndReturnsDto() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        mockSaveAssignsId();

        CreateComboRuleDTO request =
                new CreateComboRuleDTO(ComboRule.RULE_NAME, 3L, "Chore", 5.0, "Weekly Combo", BonusAction.SUM);

        BonusRuleDTO result = bonusRuleService.createBonusRule(GROUP_ID, request, ADMIN_ID);

        assertInstanceOf(ComboRuleDTO.class, result);
        assertEquals(ComboRule.RULE_NAME, result.type());
        assertEquals(3, ((ComboRuleDTO) result).requiredTasks());

        ArgumentCaptor<BonusRule> savedRule = ArgumentCaptor.forClass(BonusRule.class);
        verify(bonusRuleRepository).save(savedRule.capture());
        assertInstanceOf(ComboRule.class, savedRule.getValue());
        assertEquals(3, ((ComboRule) savedRule.getValue()).getRequiredTasks());
    }

    @Test
    void createComboBonusRuleWithUnknownCategoryThrowsNotFound() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        CreateComboRuleDTO request =
                new CreateComboRuleDTO(ComboRule.RULE_NAME, 3L, "Unknown", 5.0, "Weekly Combo", BonusAction.SUM);

        assertThrows(NoSuchEntityException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, request, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createDateBonusRulePersistsAndReturnsDto() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        mockSaveAssignsId();

        CreateDateRuleDTO request =
                new CreateDateRuleDTO(DateRule.RULE_NAME, 5.0, "October bonus", BonusAction.SUM, "10-01", "10-31");

        BonusRuleDTO result = bonusRuleService.createBonusRule(GROUP_ID, request, ADMIN_ID);

        assertInstanceOf(DateRuleDTO.class, result);
        assertEquals(DateRule.RULE_NAME, result.type());
        assertEquals(MonthDay.of(10, 1), ((DateRuleDTO) result).rangeStart());
        assertEquals(MonthDay.of(10, 31), ((DateRuleDTO) result).rangeEnd());

        ArgumentCaptor<BonusRule> savedRule = ArgumentCaptor.forClass(BonusRule.class);
        verify(bonusRuleRepository).save(savedRule.capture());
        assertInstanceOf(DateRule.class, savedRule.getValue());
        assertEquals(MonthDay.of(10, 1), ((DateRule) savedRule.getValue()).getRangeStart());
        assertEquals(MonthDay.of(10, 31), ((DateRule) savedRule.getValue()).getRangeEnd());
    }

    @Test
    void createDateBonusRuleWithInvalidRangeThrowsInvalidDateRange() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        CreateDateRuleDTO endBeforeStart =
                new CreateDateRuleDTO(DateRule.RULE_NAME, 5.0, "October bonus", BonusAction.SUM, "10-31", "10-01");
        CreateDateRuleDTO sameDay =
                new CreateDateRuleDTO(DateRule.RULE_NAME, 5.0, "October bonus", BonusAction.SUM, "10-31", "10-31");

        assertThrows(
                InvalidDateRangeException.class,
                () -> bonusRuleService.createBonusRule(GROUP_ID, endBeforeStart, ADMIN_ID));
        assertThrows(
                InvalidDateRangeException.class, () -> bonusRuleService.createBonusRule(GROUP_ID, sameDay, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any());
    }

    @Test
    void createWeekendBonusRulePersistsAndReturnsDto() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        mockSaveAssignsId();

        CreateWeekendRuleDTO request =
                new CreateWeekendRuleDTO(WeekendRule.RULE_NAME, BonusAction.PRODUCT, "Weekend Double Points", 2.0);

        BonusRuleDTO result = bonusRuleService.createBonusRule(GROUP_ID, request, ADMIN_ID);

        assertInstanceOf(WeekendRuleDTO.class, result);
        assertEquals(WeekendRule.RULE_NAME, result.type());
        assertEquals("Weekend Double Points", result.name());
        assertEquals(BonusAction.PRODUCT, result.action());
        assertEquals(2.0, result.value());

        ArgumentCaptor<BonusRule> savedRule = ArgumentCaptor.forClass(BonusRule.class);
        verify(bonusRuleRepository).save(savedRule.capture());
        assertInstanceOf(WeekendRule.class, savedRule.getValue());
        assertEquals(group, savedRule.getValue().getGroup());
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void createBonusRuleAsNonAdminThrowsMissingPermissions() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        doThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"))
                .when(groupService)
                .requireAdmin(GROUP_ID, MEMBER_ID);

        CreateBirthdayRuleDTO request =
                new CreateBirthdayRuleDTO(BirthdayRule.RULE_NAME, BonusAction.PRODUCT, "Birthday", 2.0);

        assertThrows(
                MissingPermissionsException.class,
                () -> bonusRuleService.createBonusRule(GROUP_ID, request, MEMBER_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void createBonusRuleForMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        CreateBirthdayRuleDTO request =
                new CreateBirthdayRuleDTO(BirthdayRule.RULE_NAME, BonusAction.PRODUCT, "Birthday", 2.0);

        assertThrows(
                NoSuchEntityException.class,
                () -> bonusRuleService.createBonusRule(MISSING_GROUP_ID, request, ADMIN_ID));

        verify(groupService, never()).requireAdmin(anyLong(), any());
        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    /* ====== DELETE BONUS RULE ====== */

    @Test
    void deleteBonusRuleDeactivatesIt() throws Exception {
        BirthdayRule rule = birthdayRule();
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(bonusRuleRepository.findByIdAndGroupId(RULE_ID, GROUP_ID)).thenReturn(Optional.of(rule));

        bonusRuleService.deleteBonusRule(GROUP_ID, RULE_ID, ADMIN_ID);

        assertFalse(rule.getActive());
        verify(bonusRuleRepository).save(rule);
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void deleteMissingBonusRuleThrowsNotFound() {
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

        verify(bonusRuleRepository, never()).findByIdAndGroupId(anyLong(), anyLong());
        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
    }

    @Test
    void deleteBonusRuleFromMissingGroupThrowsNotFound() {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(
                NoSuchEntityException.class,
                () -> bonusRuleService.deleteBonusRule(MISSING_GROUP_ID, RULE_ID, ADMIN_ID));

        verify(bonusRuleRepository, never()).save(any(BonusRule.class));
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
