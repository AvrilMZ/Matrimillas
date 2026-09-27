package ar.uba.fi.ingsoft1.product_example.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.user.refresh_token.RefreshTokenService;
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

    @BeforeEach
    void setup() {
        var passwordEncoder = new BCryptPasswordEncoder();
        var passwordHash = passwordEncoder.encode(PASSWORD);

        userRepository = mock();
        when(userRepository.findByUsername(anyString())).thenReturn(Optional.empty());
        when(userRepository.findByUsername(USERNAME))
                .thenReturn(Optional.of(new User(USERNAME, passwordHash, UserRole.USER)));

        var key = "0".repeat(64);
        userService = new UserService(
                new JwtService(key, 1L),
                new BCryptPasswordEncoder(),
                userRepository,
                new RefreshTokenService(1L, 20, mock()));
    }

    @Test
    void loginUser() {
        var response = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD));
        assertNotNull(response.orElseThrow());
    }

    @Test
    void loginWithWrongPassword() {
        var response = userService.loginUser(new UserLoginDTO(USERNAME, PASSWORD + "_wrong"));
        assertEquals(Optional.empty(), response);
    }

    @Test
    void loginNonexistentUser() {
        var response = userService.loginUser(new UserLoginDTO(USERNAME + "_wrong", PASSWORD));
        assertEquals(Optional.empty(), response);
    }

    @Test
    void createUserSavesNewUser() {
        var response = userService.createUser(new UserCreateDTO("new_user", PASSWORD, UserRole.USER));

        assertNotNull(response.orElseThrow());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void createUserThatAlreadyExistsLogsIn() {
        var response = userService.createUser(new UserCreateDTO(USERNAME, PASSWORD, UserRole.USER));

        assertNotNull(response.orElseThrow());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void createUserThatAlreadyExistsWithWrongPassword() {
        var response = userService.createUser(new UserCreateDTO(USERNAME, PASSWORD + "_wrong", UserRole.USER));

        assertEquals(Optional.empty(), response);
    }

    @Test
    void loadUserByUsernameReturnsUserWithRole() {
        var user = userService.loadUserByUsername(USERNAME);

        assertEquals(USERNAME, user.getUsername());
        assertEquals(
                UserRole.USER.toStringWithPrefix(),
                user.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void loadUserByUsernameOfNonexistentUser() {
        assertThrows(UsernameNotFoundException.class, () -> userService.loadUserByUsername(USERNAME + "_wrong"));
    }
}
