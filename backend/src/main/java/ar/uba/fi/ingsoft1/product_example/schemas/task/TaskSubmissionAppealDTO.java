package ar.uba.fi.ingsoft1.product_example.schemas.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;

public record TaskSubmissionAppealDTO(
        @Size(max = 1000, message = "Comment cannot exceed 1000 characters") String comment,
        @Valid TaskEvidenceDTO evidence) {

    @JsonIgnore
    @AssertTrue(message = "An appeal must include new evidence or a comment")
    public boolean isEvidenceOrCommentPresent() {
        boolean hasEvidence = evidence != null;
        boolean hasComment = comment != null && !comment.isBlank();
        return hasEvidence || hasComment;
    }
}
