package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.InvalidTokenException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.PasswordReuseException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.session.TokenDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.AdminUserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ForgotPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.PublicUserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.ResetPasswordDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserStatusUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.user.UserUpdateDTO;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import lombok.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
    ResponseEntity<TokenDTO> signUp(@Valid @NonNull @RequestBody UserCreateDTO data) throws DuplicateEntityException {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUserAndLogin(data));
    }

    @GetMapping(path = "/user", produces = "application/json")
    @Operation(summary = "Get the authenticated user")
    ResponseEntity<UserDTO> getUser(@AuthenticationPrincipal JwtUserDetails user) throws UserNotFoundException {
        return userService
                .findByIdAsUserDTO(user.userId())
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new UserNotFoundException(user.username()));
    }

    @GetMapping(path = "/admin/users", produces = "application/json")
    @Operation(summary = "List all platform users (superadmin only)")
    @ApiResponse(responseCode = "200", description = "Platform users returned")
    @ApiResponse(responseCode = "403", description = "Superadmin permission required", content = @Content)
    @PreAuthorize("hasRole('SUPERADMIN')")
    ResponseEntity<List<AdminUserDTO>> getAllUsers() {
        return ResponseEntity.ok(userService.findAllUsersForAdmin());
    }

    @PatchMapping(path = "/admin/users/{username}/status")
    @Operation(summary = "Suspend or reactivate a platform user (superadmin only)")
    @ApiResponse(responseCode = "204", description = "User status updated")
    @ApiResponse(responseCode = "403", description = "Superadmin permission required", content = @Content)
    @ApiResponse(responseCode = "404", description = "User not found")
    @ApiResponse(responseCode = "409", description = "A superadmin cannot suspend their own account")
    @PreAuthorize("hasRole('SUPERADMIN')")
    ResponseEntity<Void> updateUserStatus(
            @PathVariable String username,
            @Valid @NonNull @RequestBody UserStatusUpdateDTO data,
            @AuthenticationPrincipal JwtUserDetails actingUser)
            throws UserNotFoundException, ConflictException {
        userService.updateUserStatus(username, data.userStatus(), actingUser.username());
        return ResponseEntity.noContent().build();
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
                            schema =
                                    @Schema(
                                            type = "object",
                                            oneOf = {UserDTO.class, PublicUserDTO.class})))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content)
    @ApiResponse(responseCode = "404", description = "User not found")
    ResponseEntity<?> getUserByUsername(@PathVariable String username, @AuthenticationPrincipal JwtUserDetails user)
            throws UserNotFoundException {
        return userService
                .findByIdAsUserDTO(userService.getUserIdByUsername(username))
                .map(userDTO -> {
                    var loggedUsed = user.username().equals(userDTO.username());
                    if (!loggedUsed) return new PublicUserDTO(userDTO.username(), userDTO.displayName());
                    return userDTO;
                })
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new UserNotFoundException(username));
    }

    @PostMapping(path = "/users/forgot-password")
    @Operation(summary = "Request password reset link")
    @ApiResponse(responseCode = "200", description = "Password reset email sent")
    @ApiResponse(responseCode = "400", description = "Invalid request")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    public ResponseEntity<Void> forgotPassword(@Valid @NonNull @RequestBody ForgotPasswordDTO data)
            throws UserNotFoundException {
        userService.requestPasswordReset(data.email());
        return ResponseEntity.ok().build();
    }

    @PostMapping(path = "/users/reset-password", produces = "application/json")
    @Operation(summary = "Reset password and obtain session tokens")
    @ApiResponse(responseCode = "200", description = "Password reset successfully")
    @ApiResponse(responseCode = "400", description = "Invalid token or password")
    public ResponseEntity<TokenDTO> resetPassword(@Valid @NonNull @RequestBody ResetPasswordDTO data)
            throws InvalidTokenException, PasswordReuseException {
        TokenDTO tokenDto = userService.resetPasswordAndLogin(data.token(), data.password());
        return ResponseEntity.ok(tokenDto);
    }

    @PatchMapping(path = "/user", produces = "application/json")
    @Operation(summary = "Update the authenticated user")
    @ApiResponse(responseCode = "204", description = "User updated")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    @ApiResponse(responseCode = "409", description = "Email already exists")
    ResponseEntity<Void> updateUser(
            @AuthenticationPrincipal JwtUserDetails user, @Valid @NonNull @RequestBody UserUpdateDTO data)
            throws DuplicateEntityException, NoSuchEntityException {
        userService.updateUserAsUserDTO(user.userId(), data);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping(path = "/user")
    @Operation(summary = "Delete the authenticated user")
    @ApiResponse(responseCode = "204", description = "User deleted")
    @ApiResponse(
            responseCode = "409",
            description = "The user administers a group and must transfer ownership or dissolve it first")
    @ApiResponse(responseCode = "404", description = "User no longer exists")
    ResponseEntity<Void> deleteUser(@AuthenticationPrincipal JwtUserDetails user)
            throws NoSuchEntityException, ConflictException {
        userService.deleteUser(user.userId());
        return ResponseEntity.noContent().build();
    }
}
