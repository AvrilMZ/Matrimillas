package ar.uba.fi.ingsoft1.product_example;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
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
class GroupCategoryIntegrationTest {

    private static final AtomicLong USER_SEQUENCE = new AtomicLong();

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsReadsAndUpdatesCategoryThroughApi() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken);

        mockMvc.perform(
                        post("/groups/{groupId}/categories", groupId)
                                .header("Authorization", bearer(accessToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "name": "Chores",
                                  "maxSubmissions": 3,
                                  "cooldown": "PT1H"
                                }
                                """))
                .andExpectAll(
                        status().isCreated(),
                        header().string("Location", "/groups/" + groupId + "/categories/Chores"),
                        jsonPath("$.groupId").value((int) groupId),
                        jsonPath("$.name").value("Chores"),
                        jsonPath("$.maxSubmissions").value(3),
                        jsonPath("$.cooldown").value("PT1H"));

        mockMvc.perform(get("/groups/{groupId}/categories", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[?(@.name == 'Tareas del hogar')].name", hasSize(1)),
                        jsonPath("$[?(@.name == 'Chores')].name", hasSize(1)));

        mockMvc.perform(get("/groups/{groupId}/categories/{categoryName}", groupId, "CHORES")
                        .header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.name").value("Chores"));

        mockMvc.perform(
                        patch("/groups/{groupId}/categories/{categoryName}", groupId, "Chores")
                                .header("Authorization", bearer(accessToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "name": "Errands",
                                  "maxSubmissions": 2,
                                  "cooldown": "PT30M"
                                }
                                """))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.name").value("Errands"),
                        jsonPath("$.maxSubmissions").value(2),
                        jsonPath("$.cooldown").value("PT30M"));

        mockMvc.perform(get("/groups/{groupId}/categories/{categoryName}", groupId, "Errands")
                        .header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.name").value("Errands"));

        mockMvc.perform(get("/groups/{groupId}/categories/{categoryName}", groupId, "Chores")
                        .header("Authorization", bearer(accessToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsDuplicateAndInvalidCategories() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken);
        String categoriesUrl = "/groups/" + groupId + "/categories";

        createCategory(accessToken, categoriesUrl, "Chores");

        mockMvc.perform(post(categoriesUrl)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"CHORES\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post(categoriesUrl)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"x\"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get(categoriesUrl + "/Missing").header("Authorization", bearer(accessToken)))
                .andExpect(status().isNotFound());
    }

    @Test
    void categoryWritesRequireGroupAdminAndReadsRequireMembership() throws Exception {
        String adminToken = createUserAndGetAccessToken();
        String outsiderToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(adminToken);
        String categoriesUrl = "/groups/" + groupId + "/categories";

        mockMvc.perform(get(categoriesUrl).header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post(categoriesUrl)
                        .header("Authorization", bearer(outsiderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Chores\"}"))
                .andExpect(status().isForbidden());

        createCategory(adminToken, categoriesUrl, "Chores");

        mockMvc.perform(patch(categoriesUrl + "/Chores")
                        .header("Authorization", bearer(outsiderToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Errands\"}"))
                .andExpect(status().isForbidden());
    }

    private String createUserAndGetAccessToken() throws Exception {
        long sequence = USER_SEQUENCE.incrementAndGet();
        String username = "categoryuser" + sequence;
        MvcResult result = mockMvc.perform(post("/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "username": "%s",
                                  "displayName": "Category User",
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
                        .content("{\"name\":\"Category Group\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        Number groupId = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return groupId.longValue();
    }

    @Test
    void deletesCategoryAndMovesItsTasksToUncategorized() throws Exception {
        String accessToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(accessToken);
        String categoriesUrl = "/groups/" + groupId + "/categories";
        createCategory(accessToken, categoriesUrl, "Limpieza");
        long taskId = createTaskAndGetId(groupId, accessToken, "Limpieza");

        mockMvc.perform(get(categoriesUrl + "/Limpieza/deletion-preview").header("Authorization", bearer(accessToken)))
                .andExpectAll(status().isOk(), jsonPath("$.openTasks").value(1));

        mockMvc.perform(delete(categoriesUrl + "/Limpieza").header("Authorization", bearer(accessToken)))
                .andExpect(status().isNoContent());

        // the test runs in a single transaction: flushing sends the deletion to the database now
        entityManager.flush();
        entityManager.clear();

        mockMvc.perform(get(categoriesUrl).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[?(@.name == 'Limpieza')].name", hasSize(0)),
                        jsonPath("$[?(@.name == 'Sin categoria')].name", hasSize(1)));

        mockMvc.perform(get("/groups/{groupId}/tasks", groupId).header("Authorization", bearer(accessToken)))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[?(@.taskId == " + taskId + ")].categoryName", hasItem("Sin categoria")));
    }

    @Test
    void categoryDeletionRequiresGroupAdmin() throws Exception {
        String adminToken = createUserAndGetAccessToken();
        String outsiderToken = createUserAndGetAccessToken();
        long groupId = createGroupAndGetId(adminToken);
        String categoriesUrl = "/groups/" + groupId + "/categories";
        createCategory(adminToken, categoriesUrl, "Limpieza");

        mockMvc.perform(delete(categoriesUrl + "/Limpieza").header("Authorization", bearer(outsiderToken)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get(categoriesUrl + "/Limpieza").header("Authorization", bearer(adminToken)))
                .andExpect(status().isOk());
    }

    private long createTaskAndGetId(long groupId, String accessToken, String categoryName) throws Exception {
        entityManager.flush();
        entityManager.clear();

        MvcResult result = mockMvc.perform(post("/groups/{groupId}/tasks", groupId)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "title": "Barrer la cocina",
                                  "maxMembersPerSubmission": 1,
                                  "dueDate": "2030-01-01T12:00:00.000Z",
                                  "approvalMethod": "NO_APPROVAL_NEEDED",
                                  "priority": "MEDIUM",
                                  "categoryName": "%s"
                                }
                                """
                                        .formatted(categoryName)))
                .andExpect(status().isCreated())
                .andReturn();
        Number taskId = JsonPath.read(result.getResponse().getContentAsString(), "$.taskId");
        return taskId.longValue();
    }

    private void createCategory(String accessToken, String categoriesUrl, String name) throws Exception {
        mockMvc.perform(post(categoriesUrl)
                        .header("Authorization", bearer(accessToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated());
    }

    private String bearer(String accessToken) {
        return "Bearer " + accessToken;
    }
}
