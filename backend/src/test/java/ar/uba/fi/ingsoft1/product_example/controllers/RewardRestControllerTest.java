package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.RewardService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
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
    private static final String REWARDS_URL = "/groups/1/rewards";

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
}
