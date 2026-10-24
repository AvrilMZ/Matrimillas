package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.bonusrule.BonusConditionType;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.services.BonusRuleService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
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
    private BonusRuleService bonusRuleService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveAuthenticatedUser() {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
    }

    private BonusRuleDTO bonusRuleDTO() {
        return new BonusRuleDTO(
                RULE_ID,
                GROUP_ID,
                "Weekend Double Points",
                BonusConditionType.WEEKEND,
                null,
                null,
                BonusAction.PRODUCT,
                2.0,
                true);
    }

    /* ====== GET ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getBonusRulesReturnsOk() throws Exception {
        when(bonusRuleService.getBonusRules(eq(GROUP_ID), eq(GROUP_ADMIN_ID))).thenReturn(List.of(bonusRuleDTO()));

        mockMvc.perform(get(RULES_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].id").value(RULE_ID),
                        jsonPath("$[0].groupId").value(GROUP_ID),
                        jsonPath("$[0].name").value("Weekend Double Points"),
                        jsonPath("$[0].action").value("PRODUCT"),
                        jsonPath("$[0].value").value(2.0),
                        jsonPath("$[0].conditionType").value("WEEKEND"),
                        jsonPath("$[0].active").value(true));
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
    void createBonusRuleReturnsCreated() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(bonusRuleDTO());

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\":\"Weekend Double Points\",\"action\":\"PRODUCT\",\"value\":2.0,\"conditionType\":\"WEEKEND\"}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(RULE_ID),
                        jsonPath("$.action").value("PRODUCT"),
                        jsonPath("$.active").value(true));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createDateRangeBonusRuleReturnsCreated() throws Exception {
        BonusRuleDTO dto = new BonusRuleDTO(
                RULE_ID,
                GROUP_ID,
                "October bonus",
                BonusConditionType.DATE_RANGE,
                LocalDate.of(2026, 10, 1),
                LocalDate.of(2026, 10, 31),
                BonusAction.SUM,
                5.0,
                true);
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(dto);

        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\":\"October bonus\",\"action\":\"SUM\",\"value\":5.0,\"conditionType\":\"DATE_RANGE\",\"startDate\":\"2026-10-01\",\"endDate\":\"2026-10-31\"}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.conditionType").value("DATE_RANGE"),
                        jsonPath("$.startDate").value("2026-10-01"),
                        jsonPath("$.endDate").value("2026-10-31"));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"action\":\"PRODUCT\",\"value\":2.0,\"conditionType\":\"WEEKEND\"}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithoutActionReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"No action\",\"value\":2.0,\"conditionType\":\"WEEKEND\"}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithoutValueReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"No value\",\"action\":\"PRODUCT\",\"conditionType\":\"WEEKEND\"}"))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithMalformedBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(post(RULES_URL).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Broken\","))
                .andExpect(status().isBadRequest());

        verify(bonusRuleService, never()).createBonusRule(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createBonusRuleWithInvalidDateRangeThrowsIllegalArgument() throws Exception {
        when(bonusRuleService.createBonusRule(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenThrow(new IllegalArgumentException("Invalid date range for bonus rule"));

        var exception = assertThrows(
                jakarta.servlet.ServletException.class,
                () -> mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\":\"Bad range\",\"action\":\"SUM\",\"value\":1.0,\"conditionType\":\"DATE_RANGE\",\"startDate\":\"2026-10-31\",\"endDate\":\"2026-10-01\"}")));

        assertInstanceOf(IllegalArgumentException.class, exception.getCause());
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
                                        "{\"name\":\"Nope\",\"action\":\"PRODUCT\",\"value\":2.0,\"conditionType\":\"WEEKEND\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createBonusRuleWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(
                        post(RULES_URL)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"name\":\"Nope\",\"action\":\"PRODUCT\",\"value\":2.0,\"conditionType\":\"WEEKEND\"}"))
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
