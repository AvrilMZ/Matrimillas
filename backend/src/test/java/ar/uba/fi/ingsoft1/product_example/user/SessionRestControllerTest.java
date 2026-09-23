package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Solo se prueba el login; el UserService se mockea para aislar al controller.
@WebMvcTest(controllers = SessionRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class SessionRestControllerTest {

    private static final String VALID_BODY = "{\"username\":\"user\",\"password\":\"password\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void loginWithValidCredentials() throws Exception {
        when(userService.loginUser(any())).thenReturn(Optional.of(new TokenDTO("access", "refresh")));

        var request = post("/sessions").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(
                status().isCreated(),
                jsonPath("$.accessToken").value("access")
        );
    }

    @Test
    void loginWithInvalidCredentialsReturnsUnauthorized() throws Exception {
        when(userService.loginUser(any())).thenReturn(Optional.empty());

        var request = post("/sessions").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(status().isUnauthorized());
    }

    @Test
    void loginWithBlankPasswordReturnsBadRequest() throws Exception {
        var body = "{\"username\":\"user\",\"password\":\"\"}";

        var request = post("/sessions").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpectAll(status().isBadRequest());
    }
}
