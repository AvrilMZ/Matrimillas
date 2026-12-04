package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "DuplicateEntityProblemDetail")
public class DuplicateEntityProblemDetail extends ProblemDetail {
    public DuplicateEntityProblemDetail() {
        super(HttpStatus.CONFLICT.value());
        setTitle("Duplicate Entity");
        setType(URI.create(ProblemType.DUPLICATE_ENTITY));
    }

    @Override
    @Schema(allowableValues = ProblemType.DUPLICATE_ENTITY, example = ProblemType.DUPLICATE_ENTITY)
    public URI getType() {
        return super.getType();
    }
}
