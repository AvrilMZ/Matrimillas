package ar.uba.fi.ingsoft1.product_example.config.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

class JwtAuthenticationProviderTest {

    private JwtService jwtService;
    private UserRepository userRepository;
    private JwtAuthenticationProvider provider;

    @BeforeEach
    void setUp() {
        jwtService = mock(JwtService.class);
        userRepository = mock(UserRepository.class);
        provider = new JwtAuthenticationProvider(jwtService, userRepository);
    }

    @Test
    void authenticatesWithTheCurrentRoleFromTheDatabase() {
        var details = new JwtUserDetails(1L, "alice", UserRole.USER);
        var user = mock(User.class);
        when(jwtService.extractVerifiedUserDetails("token")).thenReturn(details);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(1L);
        when(user.getUsername()).thenReturn("alice");
        when(user.getRole()).thenReturn(UserRole.SUPERADMIN);
        when(user.isEnabled()).thenReturn(true);

        var result = provider.authenticate(new BearerTokenAuthenticationToken("token"));

        assertTrue(result.isAuthenticated());
        assertEquals(new JwtUserDetails(1L, "alice", UserRole.SUPERADMIN), result.getPrincipal());
    }

    @Test
    void rejectsValidTokenWhenUserNoLongerExists() {
        var details = new JwtUserDetails(1L, "alice", UserRole.USER);
        when(jwtService.extractVerifiedUserDetails("token")).thenReturn(details);
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(
                BadCredentialsException.class,
                () -> provider.authenticate(new BearerTokenAuthenticationToken("token")));
    }

    @Test
    void rejectsBannedUserEvenWhenTokenIsValid() {
        var details = new JwtUserDetails(1L, "alice", UserRole.SUPERADMIN);
        var user = mock(User.class);
        when(jwtService.extractVerifiedUserDetails("token")).thenReturn(details);
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(user.getUsername()).thenReturn("alice");
        when(user.isEnabled()).thenReturn(false);

        assertThrows(
                BadCredentialsException.class,
                () -> provider.authenticate(new BearerTokenAuthenticationToken("token")));
    }

    @Test
    void rejectsInvalidToken() {
        when(jwtService.extractVerifiedUserDetails("bad")).thenThrow(new JwtTokenException("bad"));

        assertThrows(
                BadCredentialsException.class, () -> provider.authenticate(new BearerTokenAuthenticationToken("bad")));
        verifyNoInteractions(userRepository);
    }
}
