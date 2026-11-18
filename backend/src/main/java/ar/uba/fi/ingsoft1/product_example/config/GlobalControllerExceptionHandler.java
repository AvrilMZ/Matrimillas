package ar.uba.fi.ingsoft1.product_example.config;

import ar.uba.fi.ingsoft1.product_example.common.exception.*;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.InvalidDateRangeException;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationNoLongerValidException;
import ar.uba.fi.ingsoft1.product_example.model.task.DueDateInvalidException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.PasswordReuseException;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.*;
import ar.uba.fi.ingsoft1.product_example.schemas.responses.InvalidRequestResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalControllerExceptionHandler extends ResponseEntityExceptionHandler {

    @ApiResponse(
            responseCode = "400",
            description = "The request is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.toList());

        var problem = new ValidationProblemDetail();
        problem.setDetail("One or more request fields are invalid");
        problem.setErrors(errors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ApiResponse(
            responseCode = "400",
            description = "The request is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = new MalformedRequestProblemDetail();
        problem.setDetail("The request body is missing or malformed");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ApiResponse(
            responseCode = "400",
            description = "The request is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = validationProblem(ex.getParameterValidationResults());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @ApiResponse(
            responseCode = "400",
            description = "The request is invalid or malformed",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidRequestResponse.class)))
    @Override
    protected ResponseEntity<Object> handleMethodValidationException(
            MethodValidationException ex,
            HttpHeaders headers,
            org.springframework.http.HttpStatus status,
            WebRequest request) {
        var problem = validationProblem(ex.getParameterValidationResults());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    private ValidationProblemDetail validationProblem(List<? extends ParameterValidationResult> validationResults) {
        var errors = new ArrayList<ValidationError>();
        for (var result : validationResults) {
            if (result instanceof ParameterErrors parameterErrors) {
                errors.addAll(parameterErrors.getFieldErrors().stream()
                        .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
                        .toList());
                continue;
            }

            var field = result.getMethodParameter().getParameterName();
            var name = field != null ? field : "request";
            errors.addAll(result.getResolvableErrors().stream()
                    .map(error -> new ValidationError(name, error.getDefaultMessage()))
                    .toList());
        }

        var problem = new ValidationProblemDetail();
        problem.setDetail("One or more request fields are invalid");
        problem.setErrors(errors);
        return problem;
    }

    @ApiResponse(
            responseCode = "409",
            description = "Entity already exists",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = DuplicateEntityProblemDetail.class)))
    @ExceptionHandler(DuplicateEntityException.class)
    public ProblemDetail handleDuplicateEntity(DuplicateEntityException ex) {
        var problem = new DuplicateEntityProblemDetail();
        problem.setDetail(ex.getMessage());
        return problem;
    }

    @ApiResponse(
            responseCode = "409",
            description = "The request conflicts with the current state of the resource",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ConflictProblemDetail.class)))
    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException ex) {
        var problem = new ConflictProblemDetail();
        problem.setDetail(ex.getMessage());
        return problem;
    }

    @ApiResponse(
            responseCode = "400",
            description = "The evidence file is missing or has an invalid type",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ExceptionHandler(InvalidEvidenceException.class)
    public ProblemDetail handleInvalidEvidence(InvalidEvidenceException ex) {
        var problem = new ValidationProblemDetail();
        problem.setDetail(ex.getMessage());
        // TODO grab fieldname from exception
        problem.setErrors(List.of(new ValidationError("file", ex.getMessage())));
        return problem;
    }

    @ApiResponse(
            responseCode = "400",
            description = "The new password must be different from the current password",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ExceptionHandler(PasswordReuseException.class)
    public ProblemDetail handlePasswordReuse(PasswordReuseException ex) {
        var problem = new ValidationProblemDetail();
        problem.setDetail(ex.getMessage());
        problem.setErrors(List.of(new ValidationError("password", ex.getMessage())));
        return problem;
    }

    @ApiResponse(
            responseCode = "400",
            description = "The start and end dates define an invalid range",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ExceptionHandler(InvalidDateRangeException.class)
    public ProblemDetail handleInvalidDateRange(InvalidDateRangeException ex) {
        var problem = new ValidationProblemDetail();
        problem.setDetail(ex.getMessage());
        problem.setErrors(List.of(new ValidationError("rangeEnd", ex.getMessage())));
        return problem;
    }

    @ApiResponse(
            responseCode = "400",
            description = "The due date must be in the future",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ValidationProblemDetail.class)))
    @ExceptionHandler(DueDateInvalidException.class)
    public ProblemDetail handleDueDateInvalid(DueDateInvalidException ex) {
        var problem = new ValidationProblemDetail();
        problem.setDetail(ex.getMessage());
        problem.setErrors(List.of(new ValidationError("dueDate", ex.getMessage())));
        return problem;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        var problem = new IntegrityProblemDetail();
        problem.setDetail("A data integrity violation occurred: "
                + ex.getMostSpecificCause().getMessage());
        return problem;
    }

    @ExceptionHandler(NoSuchEntityException.class)
    @ApiResponse(
            responseCode = "404",
            description = "The requested entity was not found",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = EntityNotFoundProblemDetail.class)))
    public ProblemDetail handleEntityNotFound(NoSuchEntityException e) {
        var problem = new EntityNotFoundProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ApiResponse(
            responseCode = "401",
            description = "The credentials provided are invalid or missing",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvalidCredentialsProblemDetail.class)))
    public ProblemDetail handleActivityNotOwned(UnauthorizedException e) {
        var problem = new InvalidCredentialsProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(MissingPermissionsException.class)
    @ApiResponse(
            responseCode = "403",
            description = "The authenticated user does not have permission to perform the requested operation",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = MissingPermissionsProblemDetail.class)))
    public ProblemDetail handleMissingPermissions(MissingPermissionsException e) {
        var problem = new MissingPermissionsProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(InvitationNoLongerValidException.class)
    @ApiResponse(
            responseCode = "410",
            description = "The invitation has expired or has already been accepted",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = InvitationNoLongerValidProblemDetail.class)))
    public ProblemDetail handleInvitationNoLongerValid(InvitationNoLongerValidException e) {
        var problem = new InvitationNoLongerValidProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(RateLimitedException.class)
    @ApiResponse(
            responseCode = "429",
            description = "The user has sent too many requests in a given amount of time",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = RateLimitedProblemDetail.class)))
    public ResponseEntity<RateLimitedProblemDetail> handleRateLimiting(RateLimitedException e) {
        var problem = new RateLimitedProblemDetail();
        problem.setDetail(e.getMessage());

        var response = ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS);
        if (e.getRetryAfterSeconds().isPresent())
            response.header(
                    HttpHeaders.RETRY_AFTER,
                    String.valueOf(e.getRetryAfterSeconds().get()));

        return response.body(problem);
    }
}
