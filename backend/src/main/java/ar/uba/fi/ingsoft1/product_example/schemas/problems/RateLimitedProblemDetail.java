package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

public class RateLimitedProblemDetail extends ProblemDetail {
    public RateLimitedProblemDetail() {
        super(HttpStatus.TOO_MANY_REQUESTS.value());
        setTitle("Too Many Requests");
        // FIXME this is too specific
        setType(URI.create(ProblemType.SUBMISSION_COOLDOWN));
    }

    @Override
    @Schema(allowableValues = ProblemType.SUBMISSION_COOLDOWN, example = ProblemType.SUBMISSION_COOLDOWN)
    public URI getType() {
        return super.getType();
    }
}
