package ar.uba.fi.ingsoft1.product_example.schemas;

import ar.uba.fi.ingsoft1.product_example.config.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "ItemNotFoundProblemDetail")
public class ItemNotFoundProblemDetail extends ProblemDetail {
    public ItemNotFoundProblemDetail() {
        super(HttpStatus.NOT_FOUND.value());
        setTitle("Item not found");
        setType(URI.create(ProblemType.ITEM_NOT_FOUND));
    }

    @Override
    @Schema(allowableValues = ProblemType.ITEM_NOT_FOUND, example = ProblemType.ITEM_NOT_FOUND)
    public URI getType() {
        return super.getType();
    }
}
