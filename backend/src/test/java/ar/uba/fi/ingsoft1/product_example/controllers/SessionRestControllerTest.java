package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Solo se prueba el login; el UserService se mockea para aislar al controller.
@WebMvcTest(controllers = SessionRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class SessionRestControllerTest {

    private static final String VALID_BODY = "{\"username\":\"user\",\"password\":\"password\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void allowExistingUsers() {
        when(userRepository.existsById(anyLong())).thenReturn(true);
    }

    @Test
    void loginWithValidCredentials() throws Exception {
        when(userService.loginUser(any())).thenReturn(new TokenDTO("access", "refresh"));

        var request = post("/sessions").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(status().isCreated(), jsonPath("$.accessToken").value("access"));
    }

    @Test
    void loginWithInvalidCredentialsReturnsUnauthorized() throws Exception {
        when(userService.loginUser(any())).thenThrow(new InvalidPasswordException());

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
