package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
public class SubmissionCooldownException extends RuntimeException {
    public SubmissionCooldownException(String message) {
        super(message);
    }
}
