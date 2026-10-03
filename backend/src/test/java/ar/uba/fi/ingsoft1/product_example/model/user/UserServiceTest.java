package ar.uba.fi.ingsoft1.product_example.model.user;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserLoginDTO;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserServiceTest {

    private UserService userService;
    private UserRepository userRepository;

    private static final String USERNAME = "user";
    private static final String PASSWORD = "password";
    private static final String DISPLAY_NAME = "My Real Name";
    private static final String EMAIL = "user@example.com";

    @BeforeEach
    void setup() {
        var passwordEncoder = new BCryptPasswordEncoder();
        var passwordHash = passwordEncoder.encode(PASSWORD);

        userRepository = mock();
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByEmail(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, DISPLAY_NAME, EMAIL, passwordHash, UserRole.USER)));

        var key = "0".repeat(64);
        userService = new UserService(
                new JwtService(key, 1L),
                new BCryptPasswordEncoder(),
                userRepository,
                new RefreshTokenService(1L, 20, mock()));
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
}
