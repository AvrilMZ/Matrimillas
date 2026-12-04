package ar.uba.fi.ingsoft1.product_example;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultMatcher;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DebtAlertIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JavaMailSender mailSender;

    @Test
    void warnsAtEightyPercentSuppressesRepeatedWarningsAndExplainsBlockAtTheLimit() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken, "Debt Alert Group");
        changeDebtLimit(accessToken, groupId, 50);

        long warningReward = createRewardAndGetId(accessToken, groupId, "Warning reward", 40);
        long smallReward = createRewardAndGetId(accessToken, groupId, "Small reward", 1);
        long limitReward = createRewardAndGetId(accessToken, groupId, "Limit reward", 9);
        long rejectedReward = createRewardAndGetId(accessToken, groupId, "Rejected reward", 1);

        redeem(accessToken, groupId, warningReward, status().isNoContent());
        redeem(accessToken, groupId, smallReward, status().isNoContent());
        redeem(accessToken, groupId, limitReward, status().isNoContent());
        redeem(accessToken, groupId, rejectedReward, status().isConflict());

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        org.mockito.Mockito.verify(mailSender, org.mockito.Mockito.times(2)).send(captor.capture());

        SimpleMailMessage warningMail = captor.getAllValues().get(0);
        assertTrue(warningMail.getText().contains("-40.0 points"));
        assertTrue(warningMail.getText().contains("Debt limit: 50 points"));
        assertFalse(warningMail.getText().contains("cannot make new reward redemptions"));

        SimpleMailMessage limitMail = captor.getAllValues().get(1);
        assertTrue(limitMail.getText().contains("-50.0 points"));
        assertTrue(limitMail.getText().contains("cannot make new reward redemptions"));

        mockMvc.perform(get("/groups/{groupId}/movements", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(3));
    }

    private void redeem(String accessToken, long groupId, long rewardId, ResultMatcher expectedStatus)
            throws Exception {
        mockMvc.perform(post("/groups/{groupId}/rewards/{rewardId}/redeem", groupId, rewardId)
                        .header("Authorization", bearer(accessToken)))
                .andExpect(expectedStatus);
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

    private String createUserAndGetAccessToken() throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = "debtalert" + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Debt Alert User",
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
}
