package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.reward.RewardNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.RewardService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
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

@WebMvcTest(controllers = RewardRestController.class)
@Import({SecurityConfig.class, JwtService.class})
public class RewardRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final Long REWARD_ID = 10L;
    private static final String GROUP_ADMIN_USERNAME = "user_1";
    private static final Long GROUP_ADMIN_ID = 1L;
    private static final String GROUP_MEMBER_USERNAME = "user_2";
    private static final Long GROUP_MEMBER_ID = 2L;
    private static final String OUTSIDER_USERNAME = "user_3";
    private static final Long OUTSIDER_ID = 3L;
    private static final String REWARDS_URL = "/groups/1/rewards";
    private static final String REDEEM_URL = "/groups/1/rewards/10/redeem";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RewardService rewardService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveAuthenticatedUser() {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
    }

    private RewardDTO rewardDTO(Long rewardId, String name, Integer cost) {
        return new RewardDTO(rewardId, GROUP_ID, name, cost);
    }

    /* ====== POST ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardReturnsCreated() throws Exception {
        when(rewardService.createReward(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenReturn(rewardDTO(REWARD_ID, "Cinema", 50));

        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":50}"))
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(REWARD_ID),
                        jsonPath("$.groupId").value(GROUP_ID),
                        jsonPath("$.name").value("Cinema"),
                        jsonPath("$.cost").value(50));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardWithBlankNameReturnsBadRequest() throws Exception {
        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\" \",\"cost\":50}"))
                .andExpect(status().isBadRequest());

        verify(rewardService, never()).createReward(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardWithoutCostReturnsBadRequest() throws Exception {
        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\"}"))
                .andExpect(status().isBadRequest());

        verify(rewardService, never()).createReward(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardWithZeroCostReturnsBadRequest() throws Exception {
        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":0}"))
                .andExpect(status().isBadRequest());

        verify(rewardService, never()).createReward(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardWithNegativeCostReturnsBadRequest() throws Exception {
        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":-50}"))
                .andExpect(status().isBadRequest());

        verify(rewardService, never()).createReward(any(Long.class), any(), any());
    }

    @Test
    @WithMockUser(username = "user_2")
    void createRewardAsNonAdminReturnsForbidden() throws Exception {
        when(rewardService.createReward(eq(GROUP_ID), any(), any()))
                .thenThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"));

        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":50}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void createRewardWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":50}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardForMissingGroupReturnsNotFound() throws Exception {
        when(rewardService.createReward(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenThrow(new GroupNotFoundException(GROUP_ID));

        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":50}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createRewardWithDuplicatedNameReturnsConflict() throws Exception {
        when(rewardService.createReward(eq(GROUP_ID), any(), eq(GROUP_ADMIN_ID)))
                .thenThrow(new DuplicateEntityException("Cinema"));

        mockMvc.perform(post(REWARDS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Cinema\",\"cost\":50}"))
                .andExpect(status().isConflict());
    }

    /* ====== GET ====== */

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void getRewardsReturnsOk() throws Exception {
        when(rewardService.getRewards(eq(GROUP_ID), eq(GROUP_MEMBER_ID)))
                .thenReturn(List.of(rewardDTO(10L, "Cinema", 50), rewardDTO(11L, "Go out with friends", 30)));

        mockMvc.perform(get(REWARDS_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].id").value(10L),
                        jsonPath("$[0].groupId").value(GROUP_ID),
                        jsonPath("$[0].name").value("Cinema"),
                        jsonPath("$[0].cost").value(50),
                        jsonPath("$[1].id").value(11L),
                        jsonPath("$[1].name").value("Go out with friends"),
                        jsonPath("$[1].cost").value(30));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void getRewardsWithoutAvailableRewardsReturnsEmptyList() throws Exception {
        when(rewardService.getRewards(eq(GROUP_ID), eq(GROUP_MEMBER_ID))).thenReturn(List.of());

        mockMvc.perform(get(REWARDS_URL))
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void getRewardsAsOutsiderReturnsForbidden() throws Exception {
        when(rewardService.getRewards(eq(GROUP_ID), eq(OUTSIDER_ID)))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        mockMvc.perform(get(REWARDS_URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void getRewardsForMissingGroupReturnsNotFound() throws Exception {
        when(rewardService.getRewards(eq(GROUP_ID), eq(GROUP_MEMBER_ID)))
                .thenThrow(new NoSuchEntityException("Group not found: " + GROUP_ID));

        mockMvc.perform(get(REWARDS_URL)).andExpect(status().isNotFound());
    }

    @Test
    void getRewardsWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(get(REWARDS_URL)).andExpect(status().isUnauthorized());
        verify(rewardService, never()).getRewards(any(), any());
    }

    /* ====== REDEEM ====== */

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void redeemRewardReturnsNoContent() throws Exception {
        mockMvc.perform(post(REDEEM_URL)).andExpect(status().isNoContent());

        verify(rewardService).redeemReward(GROUP_ID, GROUP_MEMBER_ID, REWARD_ID);
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void redeemRewardExceedingDebtLimitReturnsConflict() throws Exception {
        doThrow(new DebtLimitExceededException(10))
                .when(rewardService)
                .redeemReward(GROUP_ID, GROUP_MEMBER_ID, REWARD_ID);

        mockMvc.perform(post(REDEEM_URL)).andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void redeemRewardAsOutsiderReturnsForbidden() throws Exception {
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(rewardService)
                .redeemReward(GROUP_ID, OUTSIDER_ID, REWARD_ID);

        mockMvc.perform(post(REDEEM_URL)).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void redeemMissingRewardReturnsNotFound() throws Exception {
        doThrow(new RewardNotFoundException(REWARD_ID))
                .when(rewardService)
                .redeemReward(GROUP_ID, GROUP_MEMBER_ID, REWARD_ID);

        mockMvc.perform(post(REDEEM_URL)).andExpect(status().isNotFound());
    }

    @Test
    void redeemRewardWithoutAuthenticationReturnsUnauthorized() throws Exception {
        mockMvc.perform(post(REDEEM_URL)).andExpect(status().isUnauthorized());
        verify(rewardService, never()).redeemReward(any(), any(), any());
    }
}
