package ar.uba.fi.ingsoft1.product_example;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskValuationIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong();

    /** A moment in which the voting period of a task is open. */
    private static final Instant VOTING_OPEN = Instant.parse("2026-01-01T10:30:00Z");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TaskService taskService;

    @Test
    void valuesATaskAndExposesItsValuationHistory() throws Exception {
        String username = "valuationuser" + USER_SEQUENCE.incrementAndGet();
        String accessToken = createUserAndGetAccessToken(username);
        long groupId = createGroupAndGetId(accessToken);
        long taskId = createTaskAndGetId(groupId, accessToken, 4);

        // a task is created with the initial valuation of its creator
        mockMvc.perform(get("/groups/{groupId}/tasks", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.taskId == " + taskId + ")].averageValuation", hasItem(4.0)));

        try (MockedStatic<Instant> mockedInstant = mockStatic(Instant.class, CALLS_REAL_METHODS)) {
            mockedInstant.when(Instant::now).thenReturn(VOTING_OPEN);

            mockMvc.perform(put("/tasks/{taskId}/valuations/{username}", taskId, username)
                            .header("Authorization", bearer(accessToken))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"value\": 9}"))
                    .andExpect(status().isOk());
        }

        // the valuation of the member replaces the initial one
        mockMvc.perform(get("/groups/{groupId}/tasks", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(), jsonPath("$[?(@.taskId == " + taskId + ")].averageValuation", hasItem(9.0)));

        // when the voting period closes the average valuation of the task becomes part of its history
        ReflectionTestUtils.invokeMethod(taskService, "saveTaskValuationsAtClose");

        mockMvc.perform(get("/tasks/{taskId}/valuations", taskId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].value").value(9));
    }

    @Test
    void rejectsValuationsOfUsersThatAreNotGroupMembers() throws Exception {
        String username = "valuationuser" + USER_SEQUENCE.incrementAndGet();
        String accessToken = createUserAndGetAccessToken(username);
        long groupId = createGroupAndGetId(accessToken);
        long taskId = createTaskAndGetId(groupId, accessToken, 4);
        String outsiderToken = createUserAndGetAccessToken("valuationoutsider" + USER_SEQUENCE.incrementAndGet());

        // a member cannot value a task on behalf of another user
        mockMvc.perform(put("/tasks/{taskId}/valuations/{username}", taskId, "someoneelse")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"value\": 9}"))
                .andExpect(status().isForbidden());

        // users that do not belong to the group cannot read the valuation history
        mockMvc.perform(get("/tasks/{taskId}/valuations", taskId).header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());
    }

    private String createUserAndGetAccessToken(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Valuation User",
                                  "email": "%s@example.com",
                                  "password": "Password0*"
                                }
                                """
                                        .formatted(username, username)))
                .andExpect(status().isCreated())
                .andReturn();
        return JsonPath.read(result.getResponse().getContentAsString(), "$.accessToken");
    }

    private long createGroupAndGetId(String accessToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Valuation Group\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    private long createTaskAndGetId(long groupId, String accessToken, long initialValue) throws Exception {
        // this test runs inside a single transaction, so the group keeps the in-memory state it had
        // when it was created (without its members); clearing the context forces a reload from the DB
        entityManager.flush();
        entityManager.clear();

        MvcResult result = mockMvc.perform(post("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "title": "Clean the kitchen",
                                  "maxMembersPerSubmission": 1,
                                  "dueDate": "2030-01-01T12:00:00.000Z",
                                  "approvalMethod": "NO_APPROVAL_NEEDED",
                                  "priority": "MEDIUM",
                                  "categoryName": "Tareas del hogar",
                                  "initialValue": %d
                                }
                                """
                                        .formatted(initialValue)))
                .andExpect(status().isCreated())
                .andReturn();
        Number taskId = JsonPath.read(result.getResponse().getContentAsString(), "$.taskId");
        return taskId.longValue();
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }
}
