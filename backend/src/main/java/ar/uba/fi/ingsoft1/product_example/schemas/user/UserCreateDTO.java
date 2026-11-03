package ar.uba.fi.ingsoft1.product_example.schemas.user;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.model.user.UserCredentials;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UserCreateDTO(
        @Schema(
                        example = "johndoe123",
                        description = "Alphanumeric username between 5 and 32 characters",
                        minLength = 5,
                        maxLength = 32,
                        pattern = ValidationPatterns.ALPHANUMERIC)
                @NotBlank(message = "Username is required")
                @Size(min = 5, max = 32, message = "Username must be between 5 and 32 characters")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Username must be alphanumeric")
                String username,
        @Schema(
                        example = "JohnDoe",
                        description = "Alphanumeric display name between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64,
                        pattern = ValidationPatterns.ALPHANUMERIC)
                @NotBlank(message = "Display name is required")
                @Size(min = 3, max = 64, message = "Display name must be between 3 and 64 characters")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Display name must be alphanumeric")
                String displayName,
        @Schema(example = "john.doe@example.com", description = "Valid email address", format = "email")
                @Email(message = "Email must be a valid email address")
                @NotBlank(message = "Email is required")
                String email,
        @Schema(
                        example = "Strong1*",
                        description = "Must be 6-50 characters and contain at least one uppercase letter, "
                                + "one lowercase letter, one number, and one of: *, $, _",
                        minLength = 6,
                        maxLength = 50,
                        pattern = ValidationPatterns.PASSWORD)
                @NotBlank(message = "Password is required")
                @Size(min = 6, max = 50, message = "Password must be between 6 and 50 characters")
                @Pattern(
                        regexp = ValidationPatterns.PASSWORD,
                        message = "Password must contain an uppercase letter, lowercase letter, number, "
                                + "and one of: *, $, _")
                String password,
                @Schema(example = "2000-05-17", description = "Birth date (YYYY-MM-DD)", format = "date")
                @NotNull(message = "Birth date is required")
                @Past(message = "Birth date must be in the past")
                LocalDate birthDate)
        implements UserCredentials {}
