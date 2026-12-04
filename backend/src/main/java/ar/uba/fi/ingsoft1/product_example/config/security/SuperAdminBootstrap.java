package ar.uba.fi.ingsoft1.product_example.config.security;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
class SuperAdminBootstrap implements ApplicationRunner {

    private final String username;
    private final String email;
    private final String password;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    SuperAdminBootstrap(
            @Value("${app.superadmin.username:}") String username,
            @Value("${app.superadmin.email:}") String email,
            @Value("${app.superadmin.password:}") String password,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.username = username;
        this.email = email;
        this.password = password;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (username.isBlank() && email.isBlank() && password.isBlank()) return;
        if (username.isBlank() || email.isBlank() || password.isBlank()) {
            throw new IllegalStateException(
                    "SUPERADMIN_USERNAME, SUPERADMIN_EMAIL, and SUPERADMIN_PASSWORD must be configured together");
        }
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException(
                    "SUPERADMIN_PASSWORD must be at least 12 characters and at most 72 UTF-8 bytes");
        }

        var existingUser = userRepository.findByUsernameAndDeletedAtIsNull(username);
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (!user.getEmail().equalsIgnoreCase(email)) {
                throw new IllegalStateException("Configured superadmin username and email do not match");
            }
            if (user.getRole() != UserRole.SUPERADMIN) {
                if (!passwordEncoder.matches(password, user.getPassword())) {
                    throw new IllegalStateException(
                            "Configured credentials do not match the existing superadmin account");
                }
                user.promoteToSuperAdmin();
                userRepository.save(user);
            }
            return;
        }

        if (userRepository.existsByEmailAndDeletedAtIsNull(email)) {
            throw new IllegalStateException("Configured superadmin email is already in use");
        }
        var superadmin =
                new User(username, username, email, passwordEncoder.encode(password), UserRole.SUPERADMIN, null);
        userRepository.save(superadmin);
    }
}
