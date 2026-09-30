package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(
        name = "ValidationProblemDetail",
        example =
                """
        {
          "type": "urn:product-example:problem:validation-error",
          "title": "Invalid request",
          "status": 400,
          "detail": "One or more request fields are invalid",
          "errors": [
            {
              "field": "password",
              "reason": "Password must contain an uppercase letter, lowercase letter, number, and one of: *, $, _"
            }
          ]
        }
        """)
public class ValidationProblemDetail extends ProblemDetail {

    @Schema(description = "Validation errors grouped by request field")
    private List<ValidationError> errors;

    public ValidationProblemDetail() {
        super(HttpStatus.BAD_REQUEST.value());
        setTitle("Validation error");
        setType(URI.create(ProblemType.VALIDATION_ERROR));
    }

    @Override
    @Schema(
            description = "Identifies the validation problem",
            allowableValues = ProblemType.VALIDATION_ERROR,
            example = ProblemType.VALIDATION_ERROR)
    public URI getType() {
        return super.getType();
    }

    public List<ValidationError> getErrors() {
        return errors;
    }

    public void setErrors(List<ValidationError> errors) {
        this.errors = errors;
    }
}
