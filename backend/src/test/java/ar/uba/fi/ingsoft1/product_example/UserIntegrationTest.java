package ar.uba.fi.ingsoft1.product_example;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsUserAndFetchesCurrentUser() throws Exception {
        var signup = mockMvc.perform(post("/users")
                        .content(
                                """
                                {
                                  "username": "myuser",
                                  "displayName": "My Real Name",
                                  "email": "user@example.com",
                                  "password": "Password0*",
                                  "birthDate": "2000-05-17"
                                }
                                """)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andReturn();
        var accessToken = JsonPath.read(signup.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(get("/user").header("Authorization", "Bearer " + accessToken))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.username").value("myuser"),
                        jsonPath("$.displayName").value("My Real Name"),
                        jsonPath("$.email").value("user@example.com"),
                        jsonPath("$.birthDate").value("2000-05-17"));
    }

    @Test
    void deletedUserIsAnonymizedAndCanRegisterAgainWithTheSameUsernameAndEmail() throws Exception {
        var body =
                """
                {
                  "username": "restartuser",
                  "displayName": "Restart User",
                  "email": "restart@example.com",
                  "password": "Password0*",
                  "birthDate": "2000-05-17"
                }
                """;
        var signup = mockMvc.perform(post("/users").content(body).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated())
                .andReturn();
        var accessToken = JsonPath.read(signup.getResponse().getContentAsString(), "$.accessToken");

        mockMvc.perform(delete("/user").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/user").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/users").content(body).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isCreated());
    }
}
