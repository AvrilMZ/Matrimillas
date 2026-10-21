package ar.uba.fi.ingsoft1.product_example.common.exception;

import java.util.Optional;

public class RateLimitedException extends Exception {
    private Long retryAfterSeconds;

    public RateLimitedException(String message) {
        super(message);
    }

    public RateLimitedException(String message, Long retryAfterSeconds) {
        super(message);
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public Optional<Long> getRetryAfterSeconds() {
        return Optional.ofNullable(retryAfterSeconds);
    }
}
