package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;

public record AdminUserDTO(String username, String displayName, String email, UserStatus status) {
    public AdminUserDTO(User user) {
        this(user.getUsername(), user.getDisplayName(), user.getEmail(), user.getStatus());
    }
}
