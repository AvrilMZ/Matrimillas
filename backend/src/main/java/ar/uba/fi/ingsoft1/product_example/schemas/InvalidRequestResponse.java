package ar.uba.fi.ingsoft1.product_example.schemas;

import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;
import org.springframework.http.ProblemDetail;

@Schema(
        name = "InvalidRequestResponse",
        description = "Problem details returned when a request is invalid or malformed",
        discriminatorProperty = "type",
        discriminatorMapping = {
                @DiscriminatorMapping(
                        value = "urn:product-example:problem:validation-error",
                        schema = ValidationProblemDetail.class
                ),
                @DiscriminatorMapping(
                        value = "urn:product-example:problem:malformed-request",
                        schema = MalformedRequestProblemDetail.class
                )
        },
        oneOf = {
                ValidationProblemDetail.class,
                MalformedRequestProblemDetail.class
        }
)
public final class InvalidRequestResponse {
    private InvalidRequestResponse() {
    }
}
