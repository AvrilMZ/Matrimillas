package ar.uba.fi.ingsoft1.product_example.schemas.responses;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.MalformedRequestProblemDetail;
import ar.uba.fi.ingsoft1.product_example.schemas.problems.ValidationProblemDetail;
import io.swagger.v3.oas.annotations.media.DiscriminatorMapping;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
        name = "InvalidRequestResponse",
        description = "Problem details returned when a request is invalid or malformed",
        discriminatorProperty = "type",
        discriminatorMapping = {
            @DiscriminatorMapping(value = ProblemType.VALIDATION_ERROR, schema = ValidationProblemDetail.class),
            @DiscriminatorMapping(value = ProblemType.MALFORMED_REQUEST, schema = MalformedRequestProblemDetail.class)
        },
        oneOf = {ValidationProblemDetail.class, MalformedRequestProblemDetail.class})
public final class InvalidRequestResponse {
    private InvalidRequestResponse() {}
}
