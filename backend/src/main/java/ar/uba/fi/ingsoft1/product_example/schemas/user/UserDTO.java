package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import java.time.LocalDate;

public record UserDTO(
        String username,
        String displayName,
        String email,
        double balance,
        UserRole role,
        UserStatus status,
        LocalDate birthDate) {
    public UserDTO(User user, double balance) {
        this(
                user.getUsername(),
                user.getDisplayName(),
                user.getEmail(),
                balance,
                user.getRole(),
                user.getStatus(),
                user.getBirthDate());
    }
}
