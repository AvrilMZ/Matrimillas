package ar.uba.fi.ingsoft1.product_example.user;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Test del controller aislado: el UserService se mockea, así que no depende de la base ni de los tokens reales.
@WebMvcTest(controllers = UserRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class UserRestControllerTest {

    private static final String VALID_BODY = "{\"username\":\"user\",\"password\":\"password\",\"role\":\"USER\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void signUpCreatesUser() throws Exception {
        when(userService.createUser(any())).thenReturn(Optional.of(new TokenDTO("access", "refresh")));

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.accessToken").value("access"),
                        jsonPath("$.refreshToken").value("refresh"));
    }

    @Test
    void signUpWithExistingUserAndWrongPasswordReturnsConflict() throws Exception {
        when(userService.createUser(any())).thenReturn(Optional.empty());

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(status().isConflict());
    }

    @Test
    void signUpWithBlankUsernameReturnsBadRequest() throws Exception {
        var body = "{\"username\":\"\",\"password\":\"password\",\"role\":\"USER\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(status().isBadRequest());
    }
}
