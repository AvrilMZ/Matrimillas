package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ResetPasswordDTO(
        @NotBlank(message = "Token must not be empty") String token,
        @NotBlank(message = "Password must not be empty")
                @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
                @Pattern(
                        regexp = ValidationPatterns.PASSWORD,
                        message = "Password must contain uppercase, lowercase, number, and one of: *, $, _")
                String password,
        @NotBlank(message = "Password must not be empty")
                @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
                @Pattern(
                        regexp = ValidationPatterns.PASSWORD,
                        message = "Password must contain uppercase, lowercase, number, and one of: *, $, _")
                String repeatPassword) {}
