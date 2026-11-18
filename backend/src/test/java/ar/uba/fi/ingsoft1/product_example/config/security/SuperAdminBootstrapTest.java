package ar.uba.fi.ingsoft1.product_example.config.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/**
 * SuperAdminBootstrapTest
 * SCRUM-125: Ver usuarios de la plataforma
 */
class SuperAdminBootstrapTest {

    private static final String USERNAME = "platform_admin";
    private static final String EMAIL = "admin@example.com";
    private static final String PASSWORD = "Secur3SuperAdminPassword!";

    private UserRepository userRepository;
    private BCryptPasswordEncoder passwordEncoder;
    private ApplicationArguments arguments;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        arguments = mock(ApplicationArguments.class);
    }

    @Test
    void doesNothingWhenBootstrapIsNotConfigured() {
        bootstrap("", "", "").run(arguments);

        verifyNoInteractions(userRepository);
    }

    @Test
    void createsSuperadminWithHashedPassword() {
        when(userRepository.findByUsernameAndDeletedAtIsNull(USERNAME)).thenReturn(Optional.empty());
        when(userRepository.existsByEmailAndDeletedAtIsNull(EMAIL)).thenReturn(false);

        bootstrap(USERNAME, EMAIL, PASSWORD).run(arguments);

        var savedUser = org.mockito.ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(savedUser.capture());
        assertEquals(UserRole.SUPERADMIN, savedUser.getValue().getRole());
        assertEquals(USERNAME, savedUser.getValue().getUsername());
        assertEquals(EMAIL, savedUser.getValue().getEmail());
        org.junit.jupiter.api.Assertions.assertTrue(
                passwordEncoder.matches(PASSWORD, savedUser.getValue().getPassword()));
    }

    @Test
    void promotesExistingAccountOnlyWhenConfiguredCredentialsMatch() {
        var user = new User(USERNAME, "Admin", EMAIL, passwordEncoder.encode(PASSWORD), UserRole.USER, null);
        when(userRepository.findByUsernameAndDeletedAtIsNull(USERNAME)).thenReturn(Optional.of(user));

        bootstrap(USERNAME, EMAIL, PASSWORD).run(arguments);

        assertEquals(UserRole.SUPERADMIN, user.getRole());
        verify(userRepository).save(user);
    }

    @Test
    void doesNotPromoteExistingAccountWithDifferentPassword() {
        var user = new User(USERNAME, "Admin", EMAIL, passwordEncoder.encode(PASSWORD), UserRole.USER, null);
        when(userRepository.findByUsernameAndDeletedAtIsNull(USERNAME)).thenReturn(Optional.of(user));

        assertThrows(IllegalStateException.class, () -> bootstrap(USERNAME, EMAIL, "DifferentPassword123!")
                .run(arguments));

        assertEquals(UserRole.USER, user.getRole());
        verify(userRepository, never()).save(any());
    }

    @Test
    void rejectsPartiallyConfiguredBootstrap() {
        assertThrows(IllegalStateException.class, () -> bootstrap(USERNAME, "", PASSWORD)
                .run(arguments));

        verifyNoInteractions(userRepository);
    }

    private SuperAdminBootstrap bootstrap(String username, String email, String password) {
        return new SuperAdminBootstrap(username, email, password, userRepository, passwordEncoder);
    }
}
