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
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.session.RefreshTokenService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidPasswordException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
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
    private PasswordResetMailService passwordResetMailService;
    private JwtService jwtService;
    private RefreshTokenService refreshTokenService;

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

        var key = "0".repeat(64);
        jwtService = new JwtService(key, 1L);
        passwordResetMailService = mock(PasswordResetMailService.class);
        refreshTokenService = mock(RefreshTokenService.class);

        userService = new UserService(
                jwtService,
                passwordEncoder,
                userRepository,
                refreshTokenService,
                passwordResetMailService);
    }

    @Test
    void loginUser() throws Exception {
        var response = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertNotNull(response);
    }

    @Test
    void loginWithWrongPassword() {
        assertThrows(
                InvalidPasswordException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD + "_wrong")));
    }

    @Test
    void loginNonexistentUser() {
        assertThrows(
                UserNotFoundException.class,
                () -> userService.loginUser(new UserLoginDTO(USERNAME + "_wrong", PASSWORD)));
    }

    @Test
    void createUserSavesNewUser() throws Exception {
        var response = userService.createUser(new UserCreateDTO("new_user", DISPLAY_NAME, "new_user@example.com", PASSWORD));

        assertNotNull(response);
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUserThatAlreadyExists() {
        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(new UserCreateDTO(USERNAME, DISPLAY_NAME, "another_email@example.com", PASSWORD)));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createUserWithExistingEmail() {
        assertThrows(
                DuplicateEntityException.class,
                () -> userService.createUser(new UserCreateDTO("new_user", DISPLAY_NAME, EMAIL, PASSWORD)));
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void loadUserByUsernameOfNonexistentUser() {
        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername(USERNAME + "_wrong"));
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
        assertThrows(InvalidTokenException.class, () ->
                userService.resetPasswordAndLogin("invalid.token.here", "NewPassword123$")
        );
    }

    @Test
    void resetPasswordAndLogin_userNotFoundInDb_throwsInvalidTokenException() {
        String token = jwtService.createToken(new JwtUserDetails("ghost_user", UserRole.USER));

        assertThrows(InvalidTokenException.class, () ->
                userService.resetPasswordAndLogin(token, "NewPassword123$")
        );
    }
}