package ar.uba.fi.ingsoft1.product_example.schemas.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ForgotPasswordDTO(
        @NotBlank(message = "Email must not be empty") @Email(message = "Invalid email format") String email) {}
