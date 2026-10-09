package ar.uba.fi.ingsoft1.product_example.schemas.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Optional;

public record UserUpdateDTO(
        @Schema(
                        example = "John Doe",
                        description = "Display name between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64)
                Optional<
                                @NotBlank(message = "Display name cannot be blank")
                                @Size(min = 3, max = 64, message = "Display name must be between 3 and 64 characters")
                                String>
                        displayName,
        @Schema(example = "john.doe@example.com", description = "Valid email address", format = "email")
                Optional<
                                @NotBlank(message = "Email cannot be blank")
                                @Email(message = "Email must be a valid email address") String>
                        email) {}
