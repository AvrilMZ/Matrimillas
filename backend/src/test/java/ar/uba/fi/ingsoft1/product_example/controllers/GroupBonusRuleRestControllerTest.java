package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BirthdayRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.DateRule;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.InvalidDateRangeException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.WeekendRule;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BirthdayRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.DateRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.WeekendRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.BonusRuleServiceImpl;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.MonthDay;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web Layer Tests
 * SCRUM-97: Bonus rules of bonification
 * The BonusRuleService is mocked; only the HTTP contract is verified
 * (routing, status codes, request validation and error mapping).
 */
@WebMvcTest(controllers = GroupBonusRuleRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class GroupBonusRuleRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final Long RULE_ID = 10L;
    private static final String GROUP_ADMIN_USERNAME = "user_1";
    private static final Long GROUP_ADMIN_ID = 1L;
    private static final String RULES_URL = "/groups/1/bonus-rules";
    private static final String RULE_URL = RULES_URL + "/" + RULE_ID;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BonusRuleServiceImpl bonusRuleService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveAuthenticatedUser() {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
    }

    private BonusRuleDTO birthdayRuleDTO() {
        return new BirthdayRuleDTO(
                RULE_ID, GROUP_ID, BirthdayRule.RULE_NAME, "Birthday Double Points", BonusAction.PRODUCT, 2.0, true);
    }

    private BonusRuleDTO dateRuleDTO() {
        return new DateRuleDTO(
                RULE_ID + 1,
                GROUP_ID,
                DateRule.RULE_NAME,
                "October bonus",
                BonusAction.SUM,
                5.0,
                true,
                MonthDay.of(10, 1),
                MonthDay.of(10, 31));
    }

    private BonusRuleDTO weekendRuleDTO() {
        return new WeekendRuleDTO(
                RULE_ID + 2, GROUP_ID, WeekendRule.RULE_NAME, "Weekend Double Points", BonusAction.PRODUCT, 2.0, true);
    }

    /* ====== GET ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getBonusRulesReturnsOk() throws Exception {
        when(bonusRuleService.getBonusRules(eq(GROUP_ID), eq(GROUP_ADMIN_ID)))
                .thenReturn(List.of(birthdayRuleDTO(), dateRuleDTO(), weekendRuleDTO()));

        mockMvc.perform(get(RULES_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(3),
                        jsonPath("$[0].id").value(RULE_ID),
                        jsonPath("$[0].groupId").value(GROUP_ID),
                        jsonPath("$[0].type").value(BirthdayRule.RULE_NAME),
                        jsonPath("$[0].name").value("Birthday Double Points"),
                        jsonPath("$[0].action").value("PRODUCT"),
                        jsonPath("$[0].value").value(2.0),
                        jsonPath("$[0].active").value(true),
                        jsonPath("$[1].type").value(DateRule.RULE_NAME),
                        jsonPath("$[1].rangeStart").value("10-01"),
                        jsonPath("$[1].rangeEnd").value("10-31"),
                        jsonPath("$[2].type").value(WeekendRule.RULE_NAME),
                        jsonPath("$[2].name").value("Weekend Double Points"),
                        jsonPath("$[2].action").value("PRODUCT"),
                        jsonPath("$[2].value").value(2.0));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getBonusRulesForMissingGroupReturnsNotFound() throws Exception {
        when(bonusRuleService.getBonusRules(eq(GROUP_ID), any()))
                .thenThrow(new NoSuchEntityException("Group not found: " + GROUP_ID));

        mockMvc.perform(get(RULES_URL)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getBonusRulesAsOutsiderReturnsForbidden() throws Exception {
        when(bonusRuleService.getBonusRules(eq(GROUP_ID), any()))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        mockMvc.perform(get(RULES_URL)).andExpect(status().isForbidden());
    }

    /* ====== POST ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBirthdayBonusRuleReturnsCreated() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(birthdayRuleDTO());

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"birthday\",\"name\":\"Birthday Double Points\",\"action\":\"PRODUCT\",\"value\":2.0}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(RULE_ID),
                        jsonPath("$.type").value(BirthdayRule.RULE_NAME),
                        jsonPath("$.action").value("PRODUCT"),
                        jsonPath("$.active").value(true));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createDateBonusRuleReturnsCreated() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(dateRuleDTO());

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"date\",\"name\":\"October bonus\",\"action\":\"SUM\",\"value\":5.0,\"rangeStart\":\"10-01\",\"rangeEnd\":\"10-31\"}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.type").value(DateRule.RULE_NAME),
                        jsonPath("$.rangeStart").value("10-01"),
                        jsonPath("$.rangeEnd").value("10-31"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"99-99", "02-30"})
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createDateBonusRuleWithInvalidRangeReturnsValidationProblem(String rangeStart) throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"type\":\"date\",\"name\":\"October bonus\",\"action\":\"SUM\",\"value\":5.0,\"rangeStart\":\""
                                        + rangeStart
                                        + "\",\"rangeEnd\":\"10-31\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.VALIDATION_ERROR),
                        jsonPath("$.errors[0].field").value("rangeStart"),
                        jsonPath("$.errors[0].reason").value("Expected a valid calendar date in MM-dd format"));

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createDateBonusRuleWithReversedRangeReturnsValidationProblem() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenThrow(new InvalidDateRangeException("End date must be after the start date"));

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"date\",\"name\":\"October bonus\",\"action\":\"SUM\",\"value\":5.0,\"rangeStart\":\"10-31\",\"rangeEnd\":\"10-01\"}"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.VALIDATION_ERROR),
                        jsonPath("$.errors[0].field").value("rangeEnd"),
                        jsonPath("$.errors[0].reason").value("End date must be after the start date"));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createComboBonusRuleWithoutRequiredTasksReturnsValidationProblem() throws Exception {
        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"combo\",\"taskCategory\":\"Chores\",\"name\":\"Combo\",\"action\":\"SUM\",\"value\":2.0}"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.VALIDATION_ERROR),
                        jsonPath("$.errors[0].field").value("requiredTasks"),
                        jsonPath("$.errors[0].reason").value("Required tasks are required"));

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createComboBonusRuleWithRequiredTasksBelowMinimumReturnsValidationProblem() throws Exception {
        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"combo\",\"taskCategory\":\"Chores\",\"name\":\"Combo\",\"action\":\"SUM\",\"value\":2.0,\"requiredTasks\":1}"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.VALIDATION_ERROR),
                        jsonPath("$.errors[0].field").value("requiredTasks"),
                        jsonPath("$.errors[0].reason").value("Required tasks must be at least 2"));

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -2.5})
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createComboBonusRuleWithNonPositiveValueReturnsValidationProblem(double value) throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                "{\"type\":\"combo\",\"taskCategory\":\"Chores\",\"name\":\"Combo\",\"action\":\"SUM\",\"value\":"
                                        + value
                                        + ",\"requiredTasks\":3}"))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.VALIDATION_ERROR),
                        jsonPath("$.errors[0].field").value("value"),
                        jsonPath("$.errors[0].reason").value("Value must be positive"));

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createWeekendBonusRuleReturnsCreated() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(weekendRuleDTO());

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"weekend\",\"name\":\"Weekend Double Points\",\"action\":\"PRODUCT\",\"value\":2.0}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.type").value(WeekendRule.RULE_NAME),
                        jsonPath("$.name").value("Weekend Double Points"),
                        jsonPath("$.action").value("PRODUCT"),
                        jsonPath("$.value").value(2.0),
                        jsonPath("$.active").value(true));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"birthday\",\"name\":\" \",\"action\":\"PRODUCT\",\"value\":2.0}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithoutActionReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"birthday\",\"name\":\"No action\",\"value\":2.0}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithoutValueReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"birthday\",\"name\":\"No value\",\"action\":\"PRODUCT\"}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithoutTypeReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"No type\",\"action\":\"PRODUCT\",\"value\":2.0}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createDateBonusRuleWithoutRangeReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"date\",\"name\":\"No range\",\"action\":\"SUM\",\"value\":5.0}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithMalformedBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Broken\","))
                .andExpectAll(
                        status().isBadRequest(),
                        content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON),
                        jsonPath("$.type").value(ProblemType.MALFORMED_REQUEST));

        verify(bonusRuleService, never()).createBonusRule(anyLong(), any(), any());
    }

    @Test
    @WithMockUser(username = "user_2")
    void createBonusRuleAsNonAdminReturnsForbidden() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), any()))
                .thenThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"));

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"type\":\"combo\",\"taskCategory\":\"Chores\",\"name\":\"Nope\",\"action\":\"PRODUCT\",\"value\":2.0,\"requiredTasks\":3}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createBonusRuleWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"birthday\",\"name\":\"Nope\",\"action\":\"PRODUCT\",\"value\":2.0}"))
                .andExpect(status().isUnauthorized());
    }

    /* ====== DELETE ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void deleteBonusRuleReturnsNoContent() throws Exception {
        mockMvc.perform(delete(RULE_URL)).andExpect(status().isNoContent());

        verify(bonusRuleService).deleteBonusRule(GROUP_ID, RULE_ID, GROUP_ADMIN_ID);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void deleteMissingBonusRuleReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException("Bonus rule not found: " + RULE_ID))
                .when(bonusRuleService)
                .deleteBonusRule(eq(GROUP_ID), eq(RULE_ID), any());

        mockMvc.perform(delete(RULE_URL)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user_2")
    void deleteBonusRuleAsNonAdminReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("Only the admin of the group can do this action"))
                .when(bonusRuleService)
                .deleteBonusRule(eq(GROUP_ID), eq(RULE_ID), any());

        mockMvc.perform(delete(RULE_URL)).andExpect(status().isForbidden());
    }
}
