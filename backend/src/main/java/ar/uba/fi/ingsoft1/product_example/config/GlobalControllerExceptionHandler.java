package ar.uba.fi.ingsoft1.product_example.config;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.UnauthorizedException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotDeletableException;
import ar.uba.fi.ingsoft1.product_example.model.activity.ActivityNotOwnedException;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.*;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.method.MethodValidationException;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class GlobalControllerExceptionHandler extends ResponseEntityExceptionHandler {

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

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = new MalformedRequestProblemDetail();
        problem.setDetail("The request body is missing or malformed");
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        var problem = validationProblem(ex.getParameterValidationResults());
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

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

    @ExceptionHandler(DuplicateEntityException.class)
    public ProblemDetail handleDuplicateEntity(DuplicateEntityException ex) {
        var problem = new DuplicateEntityProblemDetail();
        problem.setDetail(ex.getMessage());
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
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public ProblemDetail handleActivityNotFound(NoSuchEntityException e) {
        var problem = new EntityNotFoundProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(UnauthorizedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public ProblemDetail handleActivityNotOwned(UnauthorizedException e) {
        var problem = new InvalidCredentialsProblemDetail();
        problem.setDetail(e.getMessage());
        return problem;
    }

    @ExceptionHandler(ActivityNotOwnedException.class)
    public ProblemDetail handleActivityNotOwned(ActivityNotOwnedException e) {
        var problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
        problem.setTitle("Forbidden");
        return problem;
    }

    @ExceptionHandler(ActivityNotDeletableException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String handleActivityNotDeletable(ActivityNotDeletableException e) {
        return e.getMessage();
    }
}
