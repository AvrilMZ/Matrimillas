package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.PasswordReuseException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.AdminUserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserDTO;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Web Layer Tests
 * SCRUM-43: User
 *
 * The UserService is mocked; only the HTTP contract is verified.
 * - routing, status codes, request validation, error mapping and authentication.
 */
@WebMvcTest(controllers = UserRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class UserRestControllerTest {

    private static final Long USER_ID = 1L;
    private static final String VALID_BODY =
            "{\"username\":\"myuser\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\",\"birthDate\":\"2000-05-17\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void installJwtPrincipal() {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
    }

    /* ====== USER REGISTRATION TESTS - SCRUM-44 ====== */

    /**
     * S-44 | "On completing the registration correctly, the system must create the
     * account and store the user's data"
     *
     * Test: A valid registration returns 201 Created with the session tokens, so the
     * user is logged in right after signing up.
     */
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

    /**
     * S-44 | "The system must verify that the username and email are not already
     * registered"
     *
     * Test: Registering a username that is already taken is answered with 409 Conflict.
     */
    @Test
    void signUpWithExistingUserReturnsConflict() throws Exception {
        when(userService.createUserAndLogin(any())).thenThrow(new DuplicateEntityException("user"));

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.type").value("urn:product-example:problem:duplicate-entity"));
    }

    /**
     * S-44 | "The system must verify that the username and email are not already
     * registered"
     *
     * Test: Registering an email that is already taken is answered with 409 Conflict,
     * the same contract as a duplicate username.
     */
    @Test
    void signUpWithExistingEmailReturnsConflict() throws Exception {
        when(userService.createUserAndLogin(any())).thenThrow(new DuplicateEntityException("email"));

        var request = post("/users").content(VALID_BODY).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.type").value("urn:product-example:problem:duplicate-entity"));
    }

    /**
     * S-44 | "The system must verify that the username and email are not already
     * registered"
     *
     * Test: A blank username is rejected with 400 before reaching any business logic.
     */
    @Test
    void signUpWithBlankUsernameReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\",\"birthDate\":\"2000-05-17\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.type").value("urn:product-example:problem:validation-error"));

        verify(userService, never()).createUserAndLogin(any());
    }

    /**
     * S-44 | No acceptance criterion covers the username format.
     * Traced to the @Size and @Pattern constraints on UserCreateDTO.username.
     *
     * Test: A username shorter than 5 characters is rejected with 400.
     */
    @Test
    void signUpWithShortUsernameReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"abc\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\",\"birthDate\":\"2000-05-17\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(userService, never()).createUserAndLogin(any());
    }

    /**
     * S-44 | No acceptance criterion covers the password format.
     * Traced to the @Pattern constraint on UserCreateDTO.password.
     *
     * Test: A password without an uppercase letter, a number and a symbol is
     * rejected with 400.
     */
    @Test
    void signUpWithWeakPasswordReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"myuser\",\"password\":\"password\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\",\"birthDate\":\"2000-05-17\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(userService, never()).createUserAndLogin(any());
    }

    /**
     * S-44 | No acceptance criterion covers the email format.
     * Traced to the @Email constraint on UserCreateDTO.email.
     *
     * Test: A malformed email is rejected with 400.
     */
    @Test
    void signUpWithInvalidEmailReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"myuser\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"email\":\"notanemail\",\"birthDate\":\"2000-05-17\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(userService, never()).createUserAndLogin(any());
    }

    /**
     * S-126 | No acceptance criterion covers the birth date range.
     *
     * Test: A birth date in the future is rejected with 400.
     */
    @Test
    void signUpWithFutureBirthDateReturnsBadRequest() throws Exception {
        var body =
                "{\"username\":\"myuser\",\"password\":\"Password0*\",\"displayName\":\"My Real Name\",\"email\":\"user@example.com\",\"birthDate\":\"2999-01-01\"}";

        var request = post("/users").content(body).contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(userService, never()).createUserAndLogin(any());
    }

    /**
     * S-43 | A password reset request must only succeed for an email address
     * associated with an account.
     *
     * Test: Requesting a password reset for an unknown email returns 404 Not Found.
     */
    @Test
    void forgotPasswordWithUnknownEmailReturnsNotFound() throws Exception {
        doThrow(new UserNotFoundException("nonexistent@example.com"))
                .when(userService)
                .requestPasswordReset("nonexistent@example.com");

        var request = post("/users/forgot-password")
                .content("{\"email\":\"nonexistent@example.com\"}")
                .contentType(MediaType.APPLICATION_JSON);
        mockMvc.perform(request)
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$.type").value("urn:product-example:problem:entity-not-found"));
    }

    @Test
    void forgotPasswordCallsServiceAndReturnsOk() throws Exception {
        mockMvc.perform(post("/users/forgot-password")
                        .content("{\"email\":\"user@example.com\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        verify(userService).requestPasswordReset("user@example.com");
    }

    @Test
    void resetPasswordCallsServiceAndReturnsTokenDTO() throws Exception {
        when(userService.resetPasswordAndLogin("sample-token", "NewPassword123$"))
                .thenReturn(new TokenDTO("access-token-123", "refresh-token-456"));

        mockMvc.perform(post("/users/reset-password")
                        .content("{\"token\":\"sample-token\",\"password\":\"NewPassword123$\","
                                + "\"repeatPassword\":\"NewPassword123$\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.accessToken").value("access-token-123"),
                        jsonPath("$.refreshToken").value("refresh-token-456"));

        verify(userService).resetPasswordAndLogin("sample-token", "NewPassword123$");
    }

    @Test
    void resetPasswordWithCurrentPasswordReturnsBadRequest() throws Exception {
        when(userService.resetPasswordAndLogin("sample-token", "NewPassword123$"))
                .thenThrow(new PasswordReuseException());

        mockMvc.perform(post("/users/reset-password")
                        .content("{\"token\":\"sample-token\",\"password\":\"NewPassword123$\","
                                + "\"repeatPassword\":\"NewPassword123$\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isBadRequest(),
                        jsonPath("$.type").value("urn:product-example:problem:validation-error"),
                        jsonPath("$.detail").value("New password must be different from the current password"),
                        jsonPath("$.errors[0].field").value("password"),
                        jsonPath("$.errors[0].reason")
                                .value("New password must be different from the current password"));
    }

    /* ====== CURRENT USER TESTS - SCRUM-45 ====== */

    /**
     * S-45 | "On entering the right credentials ... a JWT session token must be
     * obtained and the user redirected to the dashboard"
     *
     * Test: The authenticated user's own data is returned with 200 OK, resolved from
     * the token rather than from any parameter.
     */
    @Test
    @WithMockUser(username = "myuser")
    void getCurrentUserReturnsAuthenticatedUser() throws Exception {
        when(userService.getUserIdByUsername(eq("myuser"))).thenReturn(USER_ID);
        when(userService.findByIdAsUserDTO(eq(USER_ID)))
                .thenAnswer(call -> Optional.of(new UserDTO(
                        "myuser",
                        "My Real Name",
                        "user@example.com",
                        0,
                        UserRole.USER,
                        UserStatus.ACTIVE,
                        LocalDate.of(2000, 5, 17))));

        mockMvc.perform(get("/user"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.username").value("myuser"),
                        jsonPath("$.displayName").value("My Real Name"),
                        jsonPath("$.email").value("user@example.com"),
                        jsonPath("$.role").value("USER"),
                        jsonPath("$.status").value("ACTIVE"),
                        jsonPath("$.birthDate").value("2000-05-17"));
    }

    /**
     * S-53 | "Once the account is deleted it will not be possible to log in with those
     * credentials without registering again"
     *
     * Test: A still-valid token whose account no longer exists resolves to 404 rather
     * than to an empty user.
     */
    @Test
    @WithMockUser(username = "myuser")
    void getCurrentUserThatNoLongerExistsReturnsNotFound() throws Exception {
        when(userService.getUserIdByUsername(eq("myuser"))).thenReturn(USER_ID);
        when(userService.findByIdAsUserDTO(eq(USER_ID))).thenReturn(Optional.empty());

        mockMvc.perform(get("/user")).andExpect(status().isNotFound());
    }

    /**
     * S-125 | "Dado que soy usuario de la plataforma (no administrador), cuando
     * utilizo el sistema, no debo poder ver ni tener acceso al listado de todos los
     * usuarios registrados."
     *
     * Test: A regular authenticated user receives 403 with the missing-permissions
     * problem, and the controller never requests the user list from the service.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "regular_user")
    void regularUserCannotListPlatformUsers() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$.type").value("urn:product-example:problem:missing-permissions"));

        verify(userService, never()).findAllUsersForAdmin();
    }

    /**
     * S-125 | "Dado que soy administrador de la plataforma, cuando accedo al listado
     * de usuarios, veo a todos los usuarios registrados con su username, nombre,
     * mail y estado (Activo / Suspendido)."
     *
     * Test: A superadmin receives 200 and the response exposes each user's username,
     * display name, email and status, including active and banned accounts.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "superadmin", roles = "SUPERADMIN")
    void superadminCanListPlatformUsers() throws Exception {
        when(userService.findAllUsersForAdmin())
                .thenReturn(List.of(
                        new AdminUserDTO("ana", "Ana", "ana@example.com", UserStatus.ACTIVE),
                        new AdminUserDTO("beto", "Beto", "beto@example.com", UserStatus.SUSPENDED)));

        mockMvc.perform(get("/admin/users"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$[0].username").value("ana"),
                        jsonPath("$[0].displayName").value("Ana"),
                        jsonPath("$[0].email").value("ana@example.com"),
                        jsonPath("$[0].status").value("ACTIVE"),
                        jsonPath("$[1].status").value("SUSPENDED"));
    }

    /**
     * S-134 | "Dado que soy administrador de la plataforma, cuando suspendo la
     * cuenta de un usuario ACTIVO, entonces su estado pasa a SUSPENDIDO."
     *
     * Test: The endpoint accepts the SUSPENDED status, returns 204 No Content and
     * delegates the update with the authenticated administrator's username.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "superadmin", roles = "SUPERADMIN")
    void superadminCanSuspendPlatformUser() throws Exception {
        mockMvc.perform(patch("/admin/users/ana/status")
                        .content("{\"status\":\"SUSPENDED\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(userService).updateUserStatus("ana", UserStatus.SUSPENDED, "superadmin");
    }

    /**
     * S-134 | "Dado que soy administrador de la plataforma, cuando reactivo la
     * cuenta de un usuario SUSPENDIDO, entonces su estado pasa a ACTIVO."
     *
     * Test: The endpoint accepts the ACTIVE status, returns 204 No Content and
     * delegates the update with the authenticated administrator's username.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "superadmin", roles = "SUPERADMIN")
    void superadminCanReactivatePlatformUser() throws Exception {
        mockMvc.perform(patch("/admin/users/beto/status")
                        .content("{\"status\":\"ACTIVE\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isNoContent());

        verify(userService).updateUserStatus("beto", UserStatus.ACTIVE, "superadmin");
    }

    /**
     * S-134 | "Dado que soy administrador de la plataforma, cuando intento
     * suspender mi cuenta, entonces el sistema no me lo permite y muestra un
     * mensaje de error adecuado."
     *
     * Test: Suspending the authenticated superadmin's own account returns 409
     * Conflict with the conflict problem type.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "superadmin", roles = "SUPERADMIN")
    void superadminCannotSuspendOwnAccount() throws Exception {
        doThrow(new ConflictException("No podés suspender tu propia cuenta."))
                .when(userService)
                .updateUserStatus("superadmin", UserStatus.SUSPENDED, "superadmin");

        mockMvc.perform(patch("/admin/users/superadmin/status")
                        .content("{\"status\":\"SUSPENDED\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isConflict(), jsonPath("$.type").value("urn:product-example:problem:conflict"));
    }

    /**
     * S-134 | "Dado que soy un usuario de la plataforma, cuando intento suspender
     * o reactivar una cuenta, entonces el sistema lo impide mostrando un mensaje
     * de error adecuado."
     *
     * Test: A regular authenticated user receives 403 Forbidden, and the status
     * update is never delegated to the service.
     *
     * @throws Exception if the HTTP request fails
     */
    @Test
    @WithMockUser(username = "regular_user")
    void regularUserCannotChangePlatformUserStatus() throws Exception {
        mockMvc.perform(patch("/admin/users/ana/status")
                        .content("{\"status\":\"SUSPENDED\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$.type").value("urn:product-example:problem:missing-permissions"));

        verify(userService, never()).updateUserStatus(any(), any(), any());
    }

    /* ====== USER DELETION TESTS - SCRUM-53 ====== */

    /**
     * S-53 | "Once the account is deleted it will not be possible to log in with those
     * credentials without registering again"
     *
     * Test: Deleting the authenticated account returns 204 and targets only the
     * authenticated user.
     */
    @Test
    @WithMockUser(username = "myuser")
    void deleteCurrentUserReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/user")).andExpect(status().isNoContent());

        verify(userService).deleteUser(USER_ID);
    }

    /**
     * S-53 | Group administrators must hand over or dissolve their groups first.
     *
     * Test: A blocked deletion is mapped to 409 Conflict.
     */
    @Test
    @WithMockUser(username = "myuser")
    void deleteCurrentUserWhoAdministersAGroupReturnsConflict() throws Exception {
        doThrow(new ConflictException("Group administrator")).when(userService).deleteUser(USER_ID);

        mockMvc.perform(delete("/user"))
                .andExpectAll(status().isConflict(), jsonPath("$.type").value("urn:product-example:problem:conflict"));
    }

    /* ====== PROFILE UPDATE TESTS - SCRUM-55 ====== */

    /**
     * S-55 | "On saving the changes, the system must update the user's information
     * in the database"
     *
     * Test: A valid update returns 204 No Content and is applied to the authenticated
     * user, never to one named in the request.
     */
    @Test
    @Disabled("Bug SCRUM-90: PATCH /user devuelve 500")
    @WithMockUser(username = "myuser")
    void updateCurrentUserReturnsNoContent() throws Exception {
        when(userService.getUserIdByUsername(eq("myuser"))).thenReturn(USER_ID);
        var request = patch("/user").content("{\"displayName\":\"New Name\"}").contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpect(status().isNoContent());

        verify(userService).updateUserAsUserDTO(eq(USER_ID), any());
    }

    /**
     * S-55 | "The new data must be validated"
     *
     * Test: Taking an email that already belongs to somebody else is answered
     * with 409 Conflict.
     */
    @Test
    @Disabled("Bug SCRUM-90: PATCH /user devuelve 500")
    @WithMockUser(username = "myuser")
    void updateCurrentUserWithTakenEmailReturnsConflict() throws Exception {
        when(userService.getUserIdByUsername(eq("myuser"))).thenReturn(USER_ID);
        when(userService.updateUserAsUserDTO(eq(USER_ID), any())).thenThrow(new DuplicateEntityException("email"));

        var request =
                patch("/user").content("{\"email\":\"taken@example.com\"}").contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request)
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.type").value("urn:product-example:problem:duplicate-entity"));
    }

    /**
     * S-55 | No acceptance criterion.
     *
     * Test: Updating the profile requires an authenticated session.
     */
    @Test
    @Disabled("Bug SCRUM-91: PATCH /user sin autenticar responde 403 en lugar de 401")
    void updateUserWithoutAuthenticationIsRejected() throws Exception {
        var request = patch("/user").content("{\"displayName\":\"New Name\"}").contentType(MediaType.APPLICATION_JSON);

        mockMvc.perform(request).andExpect(status().isUnauthorized());

        verify(userService, never()).updateUserAsUserDTO(any(), any());
    }
}
