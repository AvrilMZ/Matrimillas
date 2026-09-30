package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Test del controller aislado: el UserService se mockea, así que no depende de la base ni de los tokens reales.
@WebMvcTest(controllers = UserRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class UserRestControllerTest {

    private static final String VALID_BODY =
            "{\"username\":\"myuser\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @Test
    void signUpCreatesUser() throws Exception {
        when(userService.createUserAndLogin(any())).thenReturn(new TokenDTO("access", "refresh"));

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.accessToken").value("access"),
                        jsonPath("$.refreshToken").value("refresh"));
    }

    @Test
    void signUpWithExistingUserReturnsConflict() throws Exception {
        when(userService.createUserAndLogin(any())).thenThrow(new DuplicateEntityException("user"));

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.type").value("urn:product-example:problem:duplicate-entity"));
    }

    @Test
    void signUpWithBlankUsernameReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.type").value("urn:product-example:problem:validation-error"));
    }

    @Test
    @WithMockUser(username = "myuser")
    void getCurrentUserReturnsAuthenticatedUser() throws Exception {
        when(userService.findByUsername("myuser"))
                .thenReturn(
                        Optional.of(new User("myuser", "My Real Name", "user@example.com", "password", UserRole.USER)));

        mockMvc.perform(get("/user"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.username").value("myuser"),
                        jsonPath("$.displayName").value("My Real Name"),
                        jsonPath("$.email").value("user@example.com"));
    }
}
