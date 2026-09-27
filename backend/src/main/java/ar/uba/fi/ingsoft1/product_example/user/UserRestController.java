package ar.uba.fi.ingsoft1.product_example.user;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.DuplicateEntityProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.InvalidRequestResponse;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/users")
@Tag(name = "Users")
class UserRestController {
    private final UserService userService;

    @Autowired
    UserRestController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping(produces = "application/json")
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
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(data));
    }

    @Schema(
            name = "UserConflictResponse",
            description = "Conflict returned when a user cannot be created because it already exists",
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
