package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.DuplicateEntityProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.responses.InvalidRequestResponse;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ForgotPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.PublicUserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ResetPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Users")
public class UserRestController {
    private final UserService userService;

    @Autowired
    public UserRestController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping(path = "/users", produces = "application/json")
    @Operation(summary = "Create a new user")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(
            responseCode = "400",
            description = "The request body is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "User already exists",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = UserConflictResponse.class)))
    ResponseEntity<TokenDTO> signUp(@Valid @NonNull @RequestBody UserCreateDTO data) throws DuplicateEntityException {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUserAndLogin(data));
    }

    @GetMapping(path = "/user", produces = "application/json")
    @Operation(summary = "Get the authenticated user")
    @ApiResponse(responseCode = "200", description = "Authenticated user returned")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "403", description = "Access forbidden", content = @Content)
    ResponseEntity<UserDTO> getUser(Authentication authentication) {
        return userService
                .findByUsername(authentication.getName())
                .map(UserDTO::new)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping(path = "/users/{username}", produces = "application/json")
    @Operation(
            summary = "Get a user by username",
            description =
                    "Returns the full profile when the requested user is the authenticated user; otherwise returns only the username and display name.")
    @ApiResponse(
            responseCode = "200",
            description = "User returned",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(oneOf = {UserDTO.class, PublicUserDTO.class})))
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "403", description = "Access forbidden", content = @Content)
    ResponseEntity<?> getUserByUsername(@PathVariable String username, Authentication authentication) {
        if (authentication.getName().equals(username)) {
            return userService
                    .findByUsername(username)
                    .map(ResponseEntity::ok)
                    .orElse(ResponseEntity.notFound().build());
        }
        return userService
                .findByUsername(username)
                .map(PublicUserDTO::new)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(path = "/users/forgot-password")
    @Operation(summary = "Request password reset link")
    @ApiResponse(responseCode = "200", description = "Password reset email sent")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    public ResponseEntity<Void> forgotPassword(@Valid @NonNull @RequestBody ForgotPasswordDTO data) {
        userService.requestPasswordReset(data.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping(path = "/users/reset-password", produces = "application/json")
    @Operation(summary = "Reset password and obtain session tokens")
    @ApiResponse(responseCode = "200", description = "Password reset successfully")
    @ApiResponse(responseCode = "400", description = "Invalid token or password")
    public ResponseEntity<TokenDTO> resetPassword(@Valid @NonNull @RequestBody ResetPasswordDTO data)
            throws InvalidTokenException {
        TokenDTO tokenDto = userService.resetPasswordAndLogin(data.token(), data.password());
        return ResponseEntity.ok(tokenDto);
    }

    @PatchMapping(path = "/user", produces = "application/json")
    @Operation(summary = "Update the authenticated user")
    @ApiResponse(responseCode = "204", description = "User updated")
    @ApiResponse(
            responseCode = "400",
            description = "The request body is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Email already exists",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = UserConflictResponse.class)))
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "403", description = "Access forbidden", content = @Content)
    ResponseEntity<Void> updateUser(Authentication authentication, @Valid @NonNull @RequestBody UserUpdateDTO data)
            throws DuplicateEntityException, NoSuchEntityException {
        userService.updateUser(authentication.getName(), data);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(path = "/user")
    @Operation(summary = "Delete the authenticated user")
    @ApiResponse(responseCode = "204", description = "User deleted")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "403", description = "Access forbidden", content = @Content)
    ResponseEntity<Void> deleteUser(Authentication authentication) throws NoSuchEntityException {
        userService.deleteUser(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @Schema(
            name = "UserConflictResponse",
            description = "Conflict returned when a user cannot be created or updated because it already exists",
            discriminatorProperty = "type",
            discriminatorMapping = {
                @DiscriminatorMapping(
                        value = "urn:product-example:problem:duplicate-entity",
                        schema = DuplicateEntityProblemDetail.class)
            },
            oneOf = {DuplicateEntityProblemDetail.class})
    static final class UserConflictResponse {
        private UserConflictResponse() {}
    }
}
