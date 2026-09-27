package ar.uba.fi.ingsoft1.product_example.config;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.ItemNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.ValidationError;
import ar.uba.fi.ingsoft1.product_example.schemas.ValidationProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.DuplicateEntityProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.ItemNotFoundProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.MalformedRequestProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalControllerExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleMethodArgumentInvalid(MethodArgumentNotValidException ex) {
        var errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ValidationError(error.getField(), error.getDefaultMessage()))
                .collect(Collectors.toList());

        var problem = new ValidationProblemDetail();
        problem.setDetail("One or more request fields are invalid");
        problem.setType(ProblemType.VALIDATION_ERROR.getUri());
        problem.setTitle("Invalid request");
        problem.setErrors(errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleMessageNotReadable(HttpMessageNotReadableException ex) {
        var problem = new MalformedRequestProblemDetail();
        problem.setDetail("The request body is missing or malformed");
        problem.setType(ProblemType.MALFORMED_REQUEST.getUri());
        problem.setTitle("Malformed request");
        return problem;
    }

    @ExceptionHandler(DuplicateEntityException.class)
    public ProblemDetail handleDuplicateEntity(DuplicateEntityException ex) {
        var problem = new DuplicateEntityProblemDetail();
        problem.setDetail(ex.getMessage());
        problem.setType(ProblemType.DUPLICATE_ENTITY.getUri());
        problem.setTitle("Duplicate entity");
        return problem;
    }

    @ExceptionHandler(ItemNotFoundException.class)
    public ProblemDetail handleItemNotFound(ItemNotFoundException ex) {
        var problem = new ItemNotFoundProblemDetail();
        problem.setDetail(ex.getMessage());
        problem.setType(ProblemType.ITEM_NOT_FOUND.getUri());
        problem.setTitle("Item not found");
        return problem;
    }

}