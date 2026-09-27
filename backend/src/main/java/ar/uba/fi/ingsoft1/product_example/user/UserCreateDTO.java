package ar.uba.fi.ingsoft1.product_example.user;

import jakarta.validation.constraints.NotBlank;
import java.util.function.Function;
import lombok.NonNull;

public record UserCreateDTO(@NotBlank String username, @NotBlank String password, @NonNull UserRole role)
        implements UserCredentials {
    public User asUser(Function<String, String> encryptPassword) {
        return new User(username, encryptPassword.apply(password), role);
    }
}
