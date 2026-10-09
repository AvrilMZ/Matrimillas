package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "MissingPermissionsProblemDetail")
public class MissingPermissionsProblemDetail extends ProblemDetail {
    public MissingPermissionsProblemDetail() {
        super(HttpStatus.FORBIDDEN.value());
        setTitle("Missing permissions");
        setType(URI.create(ProblemType.MISSING_PERMISSIONS));
    }

    @Override
    @Schema(allowableValues = ProblemType.MISSING_PERMISSIONS, example = ProblemType.MISSING_PERMISSIONS)
    public URI getType() {
        return super.getType();
    }
}
