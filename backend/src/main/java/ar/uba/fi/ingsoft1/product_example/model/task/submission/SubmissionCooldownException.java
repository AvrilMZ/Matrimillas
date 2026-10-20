package ar.uba.fi.ingsoft1.product_example.model.task.submission;

import ar.uba.fi.ingsoft1.product_example.common.exception.RateLimitedException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.TOO_MANY_REQUESTS)
public class SubmissionCooldownException extends RateLimitedException {
    public SubmissionCooldownException(String categoryName, long cooldownSeconds) {
        super(
                String.format(
                        "You must wait %d seconds before submitting again for category %s.",
                        cooldownSeconds, categoryName),
                cooldownSeconds);
    }

    public SubmissionCooldownException(String categoryName) {
        super(String.format("You must wait before submitting again for category %s.", categoryName));
    }
}
