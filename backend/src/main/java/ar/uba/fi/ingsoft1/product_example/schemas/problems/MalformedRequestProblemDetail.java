package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "MalformedRequestProblemDetail")
public class MalformedRequestProblemDetail extends ProblemDetail {
    public MalformedRequestProblemDetail() {
        super(HttpStatus.BAD_REQUEST.value());
        setTitle("Malformed request");
        setType(URI.create(ProblemType.MALFORMED_REQUEST));
    }

    @Override
    @Schema(allowableValues = ProblemType.MALFORMED_REQUEST, example = ProblemType.MALFORMED_REQUEST)
    public URI getType() {
        return super.getType();
    }
}
