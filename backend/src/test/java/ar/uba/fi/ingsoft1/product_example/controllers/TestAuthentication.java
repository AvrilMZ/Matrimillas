package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

final class TestAuthentication {
    private TestAuthentication() {}

    static void installJwtPrincipal() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null) return;
        String username = authentication.getName();
        long userId =
                switch (username) {
                    case "member", "user_2" -> 2L;
                    case "reviewer", "user_3" -> 3L;
                    case "outsider", "user_4" -> 4L;
                    default -> 1L;
                };
        var principal = new JwtUserDetails(userId, username, UserRole.USER);
        SecurityContextHolder.getContext()
                .setAuthentication(
                        new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
