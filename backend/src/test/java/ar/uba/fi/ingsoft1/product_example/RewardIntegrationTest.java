package ar.uba.fi.ingsoft1.product_example;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RewardIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong();

    @Autowired
    private MockMvc mockMvc;

    @Test
    void rewardsAreIsolatedBetweenGroupsAndDuplicatedNamesIgnoreCase() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupA = createGroupAndGetId(accessToken, "Rewards Group A");
        long groupB = createGroupAndGetId(accessToken, "Rewards Group B");

        createReward(accessToken, groupA, "Cinema", status().isCreated());
        createReward(accessToken, groupB, "Cinema", status().isCreated());
        createReward(accessToken, groupA, "cinema", status().isConflict());
        createReward(accessToken, groupA, "  Cinema  ", status().isConflict());

        mockMvc.perform(get("/groups/{groupId}/rewards", groupA).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].groupId").value((int) groupA),
                        jsonPath("$[0].name").value("Cinema"));
    }

    @Test
    void outsiderCannotSeeAnotherGroupRewards() throws Exception {
        String adminToken = createUserAndGetAccessToken();
        String outsiderToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(adminToken, "Rewards Group");

        createReward(adminToken, groupId, "Cinema", status().isCreated());

        mockMvc.perform(get("/groups/{groupId}/rewards", groupId).header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void memberRedeemsRewardAndSeesItInMovements() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken, "Redeem Group");
        changeDebtLimit(accessToken, groupId, 50);
        long rewardId = createRewardAndGetId(accessToken, groupId, "Cinema", 30);

        redeem(accessToken, groupId, rewardId, status().isNoContent());

        mockMvc.perform(get("/groups/{groupId}/movements", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].type").value("REWARD"),
                        jsonPath("$[0].amount").value(-30.0),
                        jsonPath("$[0].description").value(containsString("Cinema")));
    }

    @Test
    void redeemWithoutEnoughPointsIsRejectedAndRecordsNothing() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken, "Redeem Group");
        long rewardId = createRewardAndGetId(accessToken, groupId, "Cinema", 30);

        redeem(accessToken, groupId, rewardId, status().isConflict());

        mockMvc.perform(get("/groups/{groupId}/movements", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(0));
    }

    @Test
    void sameRewardCanBeRedeemedTwiceUntilDebtLimitIsReached() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken, "Redeem Group");
        changeDebtLimit(accessToken, groupId, 60);
        long rewardId = createRewardAndGetId(accessToken, groupId, "Cinema", 30);

        redeem(accessToken, groupId, rewardId, status().isNoContent());
        redeem(accessToken, groupId, rewardId, status().isNoContent());
        redeem(accessToken, groupId, rewardId, status().isConflict());

        mockMvc.perform(get("/groups/{groupId}/movements", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(2));
    }

    @Test
    void outsiderCannotRedeemAnotherGroupReward() throws Exception {
        String adminToken = createUserAndGetAccessToken();
        String outsiderToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(adminToken, "Redeem Group");
        long rewardId = createRewardAndGetId(adminToken, groupId, "Cinema", 30);

        redeem(outsiderToken, groupId, rewardId, status().isForbidden());
    }

    @Test
    void rewardCannotBeRedeemedThroughAnotherGroup() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupIdA = createGroupAndGetId(accessToken, "Redeem Group A");
        long groupIdB = createGroupAndGetId(accessToken, "Redeem Group B");
        long rewardId = createRewardAndGetId(accessToken, groupIdA, "Cinema", 50);
        changeDebtLimit(accessToken, groupIdB, 50);

        redeem(accessToken, groupIdB, rewardId, status().isNotFound());
    }

    private void createReward(String accessToken, long groupId, String name, ResultMatcher expectedStatus)
            throws Exception {
        mockMvc.perform(post("/groups/{groupId}/rewards", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"cost\":50}".formatted(name)))
                .andExpect(expectedStatus);
    }

    private String createUserAndGetAccessToken() throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = "rewarduser" + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Reward User",
                                  "email": "%s@example.com",
                                  "password": "Password0*",
                                  "birthDate": "2000-05-17"
                                }
                                """
                                        .formatted(username, username)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private long createGroupAndGetId(String accessToken, String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }

    private long createRewardAndGetId(String accessToken, long groupId, String name, int cost) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups/{groupId}/rewards", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"cost\":%d}".formatted(name, cost)))
                .andExpect(status().isCreated())
                .andReturn();
        Number rewardId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return rewardId.longValue();
    }

    private void changeDebtLimit(String accessToken, long groupId, int debtLimit) throws Exception {
        mockMvc.perform(patch("/groups/{groupId}/debt-limit", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"debtLimit\":%d}".formatted(debtLimit)))
                .andExpect(status().isNoContent());
    }

    private void redeem(String accessToken, long groupId, long rewardId, ResultMatcher expectedStatus)
            throws Exception {
        mockMvc.perform(post("/groups/{groupId}/rewards/{rewardId}/redeem", groupId, rewardId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(expectedStatus);
    }
}
