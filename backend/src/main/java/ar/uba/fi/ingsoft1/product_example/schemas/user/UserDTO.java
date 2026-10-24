package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.User;

public record UserDTO(String username, String displayName, String email, double balance) {
    public UserDTO(User user) {
        this(user.getUsername(), user.getDisplayName(), user.getEmail(), user.getBalance());
    }
}
