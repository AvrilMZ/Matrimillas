package ar.uba.fi.ingsoft1.product_example.config.security;

import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.authentication.BearerTokenAuthenticationToken;

class JwtAuthenticationProvider implements AuthenticationProvider {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    JwtAuthenticationProvider(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        var bearerToken = (BearerTokenAuthenticationToken) authentication;
        try {
            var tokenDetails = jwtService.extractVerifiedUserDetails(bearerToken.getToken());
            var user = userRepository
                    .findById(tokenDetails.userId())
                    .filter(found -> found.getUsername().equals(tokenDetails.username()))
                    .filter(found -> found.isEnabled())
                    .orElseThrow(() -> new BadCredentialsException("User is unavailable"));
            var userDetails = new JwtUserDetails(user.getId(), user.getUsername(), user.getRole());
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
