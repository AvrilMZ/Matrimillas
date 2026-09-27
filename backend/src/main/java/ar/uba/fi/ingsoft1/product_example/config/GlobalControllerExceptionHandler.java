package ar.uba.fi.ingsoft1.product_example.config;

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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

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
        problem.setType(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/problems/validation-error")
                .build()
                .toUri());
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
        problem.setType(ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/problems/malformed-request")
                .build()
                .toUri());
        problem.setTitle("Malformed request");
        return problem;
    }

}