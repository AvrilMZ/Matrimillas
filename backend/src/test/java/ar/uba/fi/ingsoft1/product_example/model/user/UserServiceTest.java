package ar.uba.fi.ingsoft1.product_example.model.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshTokenRepository;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserLoginDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserServiceTest {

    private UserService userService;
    private UserRepository userRepository;
    private PasswordResetMailService passwordResetMailService;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;
    private RefreshTokenRepository refreshTokenRepository;

    private static final String USERNAME = "user";
    private static final String PASSWORD = "password";
    private static final String DISPLAY_NAME = "My Real Name";
    private static final String EMAIL = "user@example.com";

    @BeforeEach
    void setup() {

        var passwordEncoder = new BCryptPasswordEncoder();
        var passwordHash = passwordEncoder.encode(PASSWORD);
        User defaultUser = new User(USERNAME, DISPLAY_NAME, EMAIL, passwordHash, UserRole.USER);

        userRepository = mock(UserRepository.class);
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());

        when(userRepository.findByUsername(USERNAME)).thenReturn(Optional.of(defaultUser));
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(defaultUser));

        refreshTokenRepository = mock();
        var key = "0".repeat(64);
        jwtService = new JwtService(key, 1L);
        passwordResetMailService = mock(PasswordResetMailService.class);
        refreshTokenService = mock(RefreshTokenService.class);

        userService = new UserService(
                jwtService, passwordEncoder, userRepository, refreshTokenService, passwordResetMailService);
    }

    /* ====== LOGIN TESTS - SCRUM-45 ====== */

    /**
     * S-45 | "On entering the right credentials and pressing 'log in' ... a JWT
     * session token must be obtained"
     *
     * Test: Valid credentials return a session token.
     */
    @Test
    void loginUser() throws Exception {
        var response = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertNotNull(response);
    }

    /**
     * S-45 | "On entering wrong credentials the message 'wrong username or
     * password' must be shown"
     *
     * Test: A wrong password is rejected and no token is issued.
     */
    @Test
    void loginWithWrongPassword() throws Exception {
        assertThrows(
                InvalidPasswordException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD + "_wrong")));
    }
    /**
     * S-45 | "On entering wrong credentials the message 'wrong username or
     * password' must be shown"
     *
     * Test: An unknown username is rejected and no token is issued.
     */
    @Test
    void loginNonexistentUser() throws Exception {
        assertThrows(
                UserNotFoundException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME + "_wrong", PASSWORD)));
    }

    /**
     * S-45 | "Each time the user accesses the app the token duration must be
     * refreshed"
     *
     * Test: A token belonging to a deleted user no longer grants access.
     */
    @Test
    void loadUserByUsernameOfNonexistentUser() {
        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername(USERNAME + "_wrong"));
    }

    /* ====== USER REGISTRATION TESTS - SCRUM-44 ====== */

    /**
     * S-44 | "On completing the registration correctly, the system must create
     * the account and store the user's data"
     *
     * Test: A valid registration stores the new user.
     */
    @Test
    void createUserSavesNewUser() throws Exception {
        var response = userService.createUser(new UserCreateDTO("new_user", DISPLAY_NAME, EMAIL, PASSWORD));

        assertNotNull(response);
        verify(userRepository).save(any(User.class));
    }

    /**
     * S-44 | "The system must verify that the username and email are not
     * already registered"
     *
     * Test: Registering a username that is already taken is rejected and nothing
     * is stored.
     */
    @Test
    void createUserThatAlreadyExists() throws Exception {
        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(new UserCreateDTO(USERNAME, DISPLAY_NAME, EMAIL, PASSWORD)));
        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * S-44 | "The system must verify that the username and email are not
     * already registered"
     *
     * Test: Registering an email that is already taken is rejected and nothing
     * is stored.
     */
    @Test
    void createUserWithExistingEmail() throws Exception {
        when(userRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(new User("another_user", DISPLAY_NAME, EMAIL, "hash", UserRole.USER)));

        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(new UserCreateDTO("new_user", DISPLAY_NAME, EMAIL, PASSWORD)));
        verify(userRepository, never()).save(any(User.class));
    }

    /* ====== USER DELETION TESTS - SCRUM-53 ====== */

    /**
     * S-53 | "When the user confirms the action, their personal data must be
     * removed from the database"
     *
     * Test: Deleting an existing account removes the user.
     */
    @Test
    void deleteUserRemovesTheAccount() throws Exception {
        userService.deleteUser(USERNAME);

        ArgumentCaptor<User> deletedUser = ArgumentCaptor.forClass(User.class);
        verify(userRepository).delete(deletedUser.capture());

        assertEquals(USERNAME, deletedUser.getValue().getUsername());
    }

    /**
     * S-53 | "Once the account is deleted it will not be possible to log in with
     * those credentials without registering again"
     *
     * Test: Deleting an account also drops its refresh tokens, so an open session
     * cannot be renewed afterwards.
     */
    @Test
    void deleteUserDropsItsRefreshTokens() throws Exception {
        userService.deleteUser(USERNAME);

        verify(refreshTokenRepository).deleteByUser(any(User.class));
    }

    /**
     * S-53 | "When the user confirms the action, their personal data must be
     * removed from the database"
     *
     * Test: Deleting an account that does not exist fails and removes nothing.
     */
    @Test
    void deleteNonexistentUserFails() {
        assertThrows(UserNotFoundException.class, () -> userService.deleteUser(USERNAME + "_wrong"));

        verify(userRepository, never()).delete(any(User.class));
    }

    /* ====== PROFILE UPDATE TESTS - SCRUM-55 ====== */

    /**
     * S-55 | "On saving the changes, the system must update the user's information
     * in the database"
     *
     * Test: Updating the display name stores the new value.
     */
    @Test
    void updateUserChangesDisplayName() throws Exception {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User updated = userService.updateUser(USERNAME, new UserUpdateDTO(Optional.of("New Name"), Optional.empty()));

        assertEquals("New Name", updated.getDisplayName());
        assertEquals(EMAIL, updated.getEmail());
    }

    /**
     * S-55 | "On saving the changes, the system must update the user's information
     * in the database"
     *
     * Test: Updating the email stores the new value.
     */
    @Test
    void updateUserChangesEmail() throws Exception {
        when(userRepository.save(any(User.class))).thenAnswer(call -> call.getArgument(0));

        User updated =
                userService.updateUser(USERNAME, new UserUpdateDTO(Optional.empty(), Optional.of("new@example.com")));

        assertEquals("new@example.com", updated.getEmail());
        assertEquals(DISPLAY_NAME, updated.getDisplayName());
    }

    /**
     * S-55 | "The new data must be validated"
     *
     * Test: Taking an email that already belongs to somebody else is rejected and
     * nothing is stored.
     */
    @Test
    void updateUserWithEmailTakenByAnotherUserFails() {
        when(userRepository.existsByEmail("taken@example.com")).thenReturn(true);

        assertThrows(
                DuplicateEntityException.class,
                () -> userService.updateUser(
                        USERNAME, new UserUpdateDTO(Optional.empty(), Optional.of("taken@example.com"))));

        verify(userRepository, never()).save(any(User.class));
    }

    /**
     * S-55 | "On saving the changes, the system must update the user's information
     * in the database"
     *
     * Test: Updating an account that does not exist fails and stores nothing.
     */
    @Test
    void updateNonexistentUserFails() {
        assertThrows(
                UserNotFoundException.class,
                () -> userService.updateUser(
                        USERNAME + "_wrong", new UserUpdateDTO(Optional.of("New Name"), Optional.empty())));

        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void requestPasswordReset_existingUser_sendsEmail() {
        userService.requestPasswordReset(EMAIL);

        verify(passwordResetMailService).sendResetPasswordMail(eq(EMAIL), anyString());
    }

    @Test
    void requestPasswordReset_nonExistingUser_doesNothing() {
        userService.requestPasswordReset("nonexistent@example.com");

        verify(passwordResetMailService, never()).sendResetPasswordMail(anyString(), anyString());
    }

    @Test
    void resetPasswordAndLogin_validToken_updatesPasswordAndReturnsTokens() throws InvalidTokenException {
        String token = jwtService.createToken(new JwtUserDetails(USERNAME, UserRole.USER));

        TokenDTO tokens = userService.resetPasswordAndLogin(token, "NewPassword123$");

        assertNotNull(tokens);
        verify(userRepository).save(any(User.class));
        verify(refreshTokenService).deleteFor(any(User.class));
    }

    @Test
    void resetPasswordAndLogin_invalidToken_throwsInvalidTokenException() {
        assertThrows(
                InvalidTokenException.class,
                () -> userService.resetPasswordAndLogin("invalid.token.here", "NewPassword123$"));
    }

    @Test
    void resetPasswordAndLogin_userNotFoundInDb_throwsInvalidTokenException() {
        String token = jwtService.createToken(new JwtUserDetails("ghost_user", UserRole.USER));

        assertThrows(InvalidTokenException.class, () -> userService.resetPasswordAndLogin(token, "NewPassword123$"));
    }
}
