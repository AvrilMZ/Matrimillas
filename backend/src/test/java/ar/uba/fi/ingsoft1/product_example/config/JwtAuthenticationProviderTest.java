package ar.uba.fi.ingsoft1.product_example.config.security;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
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
    void authenticatesWhenTokenIsValidAndUserExists() {
        var details = new JwtUserDetails(1L, "alice", UserRole.USER);
        when(jwtService.extractVerifiedUserDetails("token")).thenReturn(details);
        when(userRepository.existsById(1L)).thenReturn(true);

        var result = provider.authenticate(new BearerTokenAuthenticationToken("token"));

        assertTrue(result.isAuthenticated());
        assertEquals(details, result.getPrincipal());
    }

    @Test
    void rejectsValidTokenWhenUserNoLongerExists() {
        var details = new JwtUserDetails(1L, "alice", UserRole.USER);
        when(jwtService.extractVerifiedUserDetails("token")).thenReturn(details);
        when(userRepository.existsById(1L)).thenReturn(false);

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
