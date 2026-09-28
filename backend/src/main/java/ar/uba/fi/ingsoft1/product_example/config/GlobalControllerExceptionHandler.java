package ar.uba.fi.ingsoft1.product_example.config;

import ar.uba.fi.ingsoft1.product_example.activities.ActivityNotDeletableException;
import ar.uba.fi.ingsoft1.product_example.activities.ActivityNotFoundException;
import ar.uba.fi.ingsoft1.product_example.activities.ActivityNotOwnedException;
import ar.uba.fi.ingsoft1.product_example.common.exception.ItemNotFoundException;
import ar.uba.fi.ingsoft1.product_example.groups.GroupNotFoundException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalControllerExceptionHandler {

    @ExceptionHandler(value = MethodArgumentNotValidException.class, produces = "text/plain")
    @ApiResponse(
            responseCode = "400",
            description = "Invalid arguments supplied",
            content =
                    @Content(
                            mediaType = "text/plain",
                            schema =
                                    @Schema(
                                            implementation = String.class,
                                            example = "Validation failed because x, y, z")))
    public ResponseEntity<String> handleMethodArgumentInvalid(MethodArgumentNotValidException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    @ExceptionHandler(ItemNotFoundException.class)
    @ApiResponse(
            responseCode = "404",
            description = "Referenced entity not found",
            content =
                    @Content(
                            mediaType = "text/plain",
                            schema = @Schema(implementation = String.class, example = "Failed to find foo with id 42")))
    public ResponseEntity<String> handleItemNotFound(ItemNotFoundException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(AccessDeniedException.class)
    @ApiResponse(responseCode = "403", description = "Invalid jwt access token supplied", content = @Content)
    public ResponseEntity<String> handleAccessDenied(AccessDeniedException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.FORBIDDEN);
    }

    @ExceptionHandler(ActivityNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleActivityNotFound(ActivityNotFoundException e) {
        return e.getMessage();
    }

    @ExceptionHandler(ActivityNotOwnedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleActivityNotOwned(ActivityNotOwnedException e) {
        return e.getMessage();
    }

    @ExceptionHandler(ActivityNotDeletableException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleActivityNotDeletable(ActivityNotDeletableException e) {
        return e.getMessage();
    }

    @ExceptionHandler(GroupNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleGroupNotFound(GroupNotFoundException e) {
        return e.getMessage();
    }
}
