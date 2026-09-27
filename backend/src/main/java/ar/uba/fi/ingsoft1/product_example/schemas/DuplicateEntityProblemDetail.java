package ar.uba.fi.ingsoft1.product_example.schemas;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.ProblemDetail;

import java.net.URI;

@Schema(name = "DuplicateEntityProblemDetail")
public class DuplicateEntityProblemDetail extends ProblemDetail {
    public DuplicateEntityProblemDetail() {
        super(409);
    }

    @Override
    @Schema(
            allowableValues = "urn:product-example:problem:duplicate-entity",
            example = "urn:product-example:problem:duplicate-entity"
    )
    public URI getType() {
        return super.getType();
    }
}
