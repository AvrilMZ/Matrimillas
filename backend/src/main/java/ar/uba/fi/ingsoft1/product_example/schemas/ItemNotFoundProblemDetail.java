package ar.uba.fi.ingsoft1.product_example.schemas;

import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.ProblemDetail;

import java.net.URI;

@Schema(name = "ItemNotFoundProblemDetail")
public class ItemNotFoundProblemDetail extends ProblemDetail {
    public ItemNotFoundProblemDetail() {
        super(404);
    }

    @Override
    @Schema(
            allowableValues = "urn:product-example:problem:item-not-found",
            example = "urn:product-example:problem:item-not-found"
    )
    public URI getType() {
        return super.getType();
    }
}
