package ar.uba.fi.ingsoft1.product_example.config.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

class JwtAuthenticationProvider implements AuthenticationProvider {

    private final JwtService jwtService;

    JwtAuthenticationProvider(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        var bearerToken = (BearerTokenAuthenticationToken) authentication;
        try {
            var userDetails = jwtService.extractVerifiedUserDetails(bearerToken.getToken());
            return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
        } catch (JwtTokenException exception) {
            throw new BadCredentialsException("Invalid JWT", exception);
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return BearerTokenAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
