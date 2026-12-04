package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "IntegrityProblemDetail")
public class IntegrityProblemDetail extends ProblemDetail {
    public IntegrityProblemDetail() {
        super(HttpStatus.UNPROCESSABLE_CONTENT.value());
        setTitle("Integrity violation");
        setType(URI.create(ProblemType.INTEGRITY_VIOLATION));
    }

    @Override
    @Schema(allowableValues = ProblemType.INTEGRITY_VIOLATION, example = ProblemType.INTEGRITY_VIOLATION)
    public URI getType() {
        return super.getType();
    }
}
