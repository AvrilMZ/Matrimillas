package ar.uba.fi.ingsoft1.product_example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class TaskPaginationIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    void pagesTasksMostRecentFirstAndAppliesFilters() throws Exception {
        String username = "paginationuser" + USER_SEQUENCE.incrementAndGet();
        String accessToken = createUserAndGetAccessToken(username);
        long groupId = createGroupAndGetId(accessToken);
        createTask(groupId, accessToken, "ZZ older task", "LOW");
        createTask(groupId, accessToken, "AA newer task", "HIGH");

        String firstPage = mockMvc.perform(get("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .param("page", "0")
                        .param("size", "1"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].title").value("AA newer task"),
                        jsonPath("$.page").value(0),
                        jsonPath("$.size").value(1),
                        jsonPath("$.last").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertEquals(2, ((Number) JsonPath.read(firstPage, "$.totalElements")).intValue());
        assertEquals(2, ((Number) JsonPath.read(firstPage, "$.totalPages")).intValue());

        mockMvc.perform(get("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .param("page", "1")
                        .param("size", "1"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].title").value("ZZ older task"),
                        jsonPath("$.page").value(1),
                        jsonPath("$.last").value(true));

        mockMvc.perform(get("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .param("title", "zz")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].title").value("ZZ older task"),
                        jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .param("priority", "HIGH")
                        .param("page", "0")
                        .param("size", "20"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.content.length()").value(1),
                        jsonPath("$.content[0].title").value("AA newer task"),
                        jsonPath("$.totalElements").value(1));
    }

    private String createUserAndGetAccessToken(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Pagination User",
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

    private long createGroupAndGetId(String accessToken) throws Exception {
        MvcResult result = mockMvc.perform(post("/groups")
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Pagination Group\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    private void createTask(long groupId, String accessToken, String title, String priority) throws Exception {
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(post("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "title": "%s",
                                  "maxMembersPerSubmission": 1,
                                  "dueDate": "2030-01-01",
                                  "approvalMethod": "NO_APPROVAL_NEEDED",
                                  "priority": "%s",
                                  "categoryName": "Tareas del hogar",
                                  "initialValue": 5
                                }
                                """
                                        .formatted(title, priority)))
                .andExpect(status().isCreated());
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }
}
