package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(
        name = "EntityNotFoundProblemDetail",
        example =
                """
        {
          "type": "urn:product-example:problem:entity-not-found",
          "title": "Entity not found",
          "status": 404
        }
        """)
public class EntityNotFoundProblemDetail extends ProblemDetail {
    public EntityNotFoundProblemDetail() {
        super(HttpStatus.NOT_FOUND.value());
        setTitle("Entity not found");
        setType(java.net.URI.create(ProblemType.ENTITY_NOT_FOUND));
    }

    @Override
    @Schema(
            description = "Identifies the entity not found problem",
            allowableValues = ProblemType.ENTITY_NOT_FOUND,
            example = ProblemType.ENTITY_NOT_FOUND)
    public URI getType() {
        return super.getType();
    }
}
