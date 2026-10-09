package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "InvalidCredentialsProblemDetail")
public class InvalidCredentialsProblemDetail extends ProblemDetail {
    public InvalidCredentialsProblemDetail() {
        super(HttpStatus.UNAUTHORIZED.value());
        setTitle("Invalid Credentials");
        setType(URI.create(ProblemType.INVALID_CREDENTIALS));
    }

    @Override
    @Schema(allowableValues = ProblemType.INVALID_CREDENTIALS, example = ProblemType.INVALID_CREDENTIALS)
    public URI getType() {
        return super.getType();
    }
}
