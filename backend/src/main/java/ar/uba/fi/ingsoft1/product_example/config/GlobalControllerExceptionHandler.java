package ar.uba.fi.ingsoft1.product_example.config;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.ItemNotFoundException;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalControllerExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ApiResponse(
            responseCode = "422",
            description = "Request validation failed",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {
                              "type": "http://localhost:8080/problems/validation-error",
                              "title": "Invalid request",
                              "status": 422,
                              "detail": "One or more request fields are invalid",
                              "instance": "/users",
                              "errors": [
                                {
                                  "field": "password",
                                  "reason": "Password must contain an uppercase letter, lowercase letter, number, and one of: *, $, _"
                                }
                              ]
                            }
                            """)
            )
    )
    public ProblemDetail handleMethodArgumentInvalid(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> java.util.Map.of(
                        "field", error.getField(),
                        "reason", error.getDefaultMessage()
                ))
                .collect(Collectors.toList());

        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNPROCESSABLE_CONTENT,
                "One or more request fields are invalid"
        );
        problem.setType(ProblemType.VALIDATION_ERROR.getUri());
        problem.setTitle("Invalid request");
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ApiResponse(
            responseCode = "400",
            description = "Request body could not be read",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {
                              "type": "http://localhost:8080/problems/malformed-request",
                              "title": "Malformed request",
                              "status": 400,
                              "detail": "The request body is missing or malformed"
                            }
                            """)
            )
    )
    public ProblemDetail handleMessageNotReadable(HttpMessageNotReadableException ex) {
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "The request body is missing or malformed"
        );
        problem.setType(ProblemType.MALFORMED_REQUEST.getUri());
        problem.setTitle("Malformed request");
        return problem;
    }

    @ExceptionHandler(DuplicateEntityException.class)
    @ApiResponse(
            responseCode = "409",
            description = "The entity already exists",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {
                              "type": "http://localhost:8080/problems/duplicate-entity",
                              "title": "Duplicate entity",
                              "status": 409,
                              "detail": "Entity with id user already exists"
                            }
                            """)
            )
    )
    public ProblemDetail handleDuplicateEntity(DuplicateEntityException ex) {
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT,
                ex.getMessage()
        );
        problem.setType(ProblemType.DUPLICATE_ENTITY.getUri());
        problem.setTitle("Duplicate entity");
        return problem;
    }

    @ExceptionHandler(ItemNotFoundException.class)
    @ApiResponse(
            responseCode = "404",
            description = "The requested entity was not found",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(implementation = ProblemDetail.class),
                    examples = @ExampleObject(value = """
                            {
                              "type": "http://localhost:8080/problems/item-not-found",
                              "title": "Item not found",
                              "status": 404,
                              "detail": "Failed to find brand with id 99"
                            }
                            """)
            )
    )
    public ProblemDetail handleItemNotFound(ItemNotFoundException ex) {
        var problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.NOT_FOUND,
                ex.getMessage()
        );
        problem.setType(ProblemType.ITEM_NOT_FOUND.getUri());
        problem.setTitle("Item not found");
        return problem;
    }

}