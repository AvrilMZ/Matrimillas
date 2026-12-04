package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "ConflictProblemDetail")
public class ConflictProblemDetail extends ProblemDetail {
    public ConflictProblemDetail() {
        super(HttpStatus.CONFLICT.value());
        setTitle("Conflict");
        setType(URI.create(ProblemType.CONFLICT));
    }

    @Override
    @Schema(allowableValues = ProblemType.CONFLICT, example = ProblemType.CONFLICT)
    public URI getType() {
        return super.getType();
    }
}
