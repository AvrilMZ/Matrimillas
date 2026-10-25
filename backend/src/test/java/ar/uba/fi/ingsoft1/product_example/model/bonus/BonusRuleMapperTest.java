package ar.uba.fi.ingsoft1.product_example.model.bonus;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.ComboRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.Periodicity;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.ComboRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.DateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.WeekendRuleDTO;
import java.time.MonthDay;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.test.util.ReflectionTestUtils;

class BonusRuleMapperTest {

    private static final Long GROUP_ID = 1L;
    private static final Long RULE_ID = 10L;

    private BonusRuleMapper mapper;
    private Group group;

    @BeforeEach
    void setup() {
        mapper = Mappers.getMapper(BonusRuleMapper.class);

        User creator = new User("user_1", "user_1", "admin@test.com", "password", UserRole.USER);
        group = new Group("group_1", creator);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    @Test
    void mapsBirthdayRuleToItsDtoSubtype() {
        BirthdayRule rule = new BirthdayRule(group, "Birthday Double Points", BonusAction.PRODUCT, 2.0);
        ReflectionTestUtils.setField(rule, "id", RULE_ID);

        BonusRuleDTO dto = mapper.toDto(rule);

        assertInstanceOf(BirthdayRuleDTO.class, dto);
        assertEquals(RULE_ID, dto.id());
        assertEquals(GROUP_ID, dto.groupId());
        assertEquals(BirthdayRule.RULE_NAME, dto.type());
        assertEquals("Birthday Double Points", dto.name());
        assertEquals(BonusAction.PRODUCT, dto.action());
        assertEquals(2.0, dto.value());
        assertTrue(dto.active());
    }

    @Test
    void mapsComboRuleToItsDtoSubtype() {
        ComboRule rule = new ComboRule(
                group, "Weekly Combo", new GroupCategory(group, "Chore"), BonusAction.SUM, 5.0, Periodicity.WEEKLY, 3);
        ReflectionTestUtils.setField(rule, "id", RULE_ID);

        BonusRuleDTO dto = mapper.toDto(rule);

        assertInstanceOf(ComboRuleDTO.class, dto);
        assertEquals(ComboRule.RULE_NAME, dto.type());
        assertEquals(Periodicity.WEEKLY, ((ComboRuleDTO) dto).resetPeriodicity());
    }

    @Test
    void mapsDateRuleToItsDtoSubtype() {
        DateRule rule =
                new DateRule(group, "October bonus", BonusAction.SUM, 5.0, MonthDay.of(10, 1), MonthDay.of(10, 31));
        ReflectionTestUtils.setField(rule, "id", RULE_ID);

        BonusRuleDTO dto = mapper.toDto(rule);

        assertInstanceOf(DateRuleDTO.class, dto);
        assertEquals(DateRule.RULE_NAME, dto.type());
        assertEquals(MonthDay.of(10, 1), ((DateRuleDTO) dto).rangeStart());
        assertEquals(MonthDay.of(10, 31), ((DateRuleDTO) dto).rangeEnd());
    }

    @Test
    void mapsWeekendRuleToItsDtoSubtype() {
        WeekendRule rule = new WeekendRule(group, "Weekend Double Points", BonusAction.PRODUCT, 2.0);
        ReflectionTestUtils.setField(rule, "id", RULE_ID);

        BonusRuleDTO dto = mapper.toDto(rule);

        assertInstanceOf(WeekendRuleDTO.class, dto);
        assertEquals(RULE_ID, dto.id());
        assertEquals(GROUP_ID, dto.groupId());
        assertEquals(WeekendRule.RULE_NAME, dto.type());
        assertEquals("Weekend Double Points", dto.name());
        assertEquals(BonusAction.PRODUCT, dto.action());
        assertEquals(2.0, dto.value());
        assertTrue(dto.active());
    }

    @Test
    void mapsRuleWithoutGroupToDtoWithNullGroupId() {
        BirthdayRule rule = new BirthdayRule(group, "Orphan rule", BonusAction.SUM, 1.0);
        ReflectionTestUtils.setField(rule, "id", RULE_ID);
        ReflectionTestUtils.setField(rule, "group", null);

        BonusRuleDTO dto = mapper.toDto(rule);

        assertEquals(RULE_ID, dto.id());
        assertNull(dto.groupId());
    }

    @Test
    void mapsNullRuleToNullDto() {
        assertNull(mapper.toDto((BonusRule) null));
    }
}
