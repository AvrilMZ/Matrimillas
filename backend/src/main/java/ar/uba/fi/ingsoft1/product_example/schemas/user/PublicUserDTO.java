package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.User;

public record PublicUserDTO(String username, String displayName) {
    public PublicUserDTO(User user) {
        this(user.getUsername(), user.getDisplayName());
    }
}
