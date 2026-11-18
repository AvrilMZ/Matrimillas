package ar.uba.fi.ingsoft1.product_example.schemas.problems;

import ar.uba.fi.ingsoft1.product_example.common.ProblemType;
import io.swagger.v3.oas.annotations.media.Schema;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

@Schema(name = "InvitationNoLongerValidProblemDetail")
public class InvitationNoLongerValidProblemDetail extends ProblemDetail {
    public InvitationNoLongerValidProblemDetail() {
        super(HttpStatus.GONE.value());
        setTitle("Invitation no longer valid");
        setType(URI.create(ProblemType.INVITATION_NO_LONGER_VALID));
    }

    @Override
    @Schema(allowableValues = ProblemType.INVITATION_NO_LONGER_VALID, example = ProblemType.INVITATION_NO_LONGER_VALID)
    public URI getType() {
        return super.getType();
    }
}
