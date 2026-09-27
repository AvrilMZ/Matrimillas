package ar.uba.fi.ingsoft1.product_example.schemas;

import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.ProblemDetail;

@Schema(name = "MalformedRequestProblemDetail")
public class MalformedRequestProblemDetail extends ProblemDetail {
    public MalformedRequestProblemDetail() {
        super(400);
    }

    @Override
    @Schema(
            allowableValues = "urn:product-example:problem:malformed-request",
            example = "urn:product-example:problem:malformed-request")
    public URI getType() {
        return super.getType();
    }
}
