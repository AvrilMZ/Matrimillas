package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.model.user.UserCredentials;
import jakarta.validation.constraints.NotBlank;

public record UserLoginDTO(@NotBlank String username, @NotBlank String password) implements UserCredentials {}
