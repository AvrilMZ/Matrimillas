package ar.uba.fi.ingsoft1.product_example.schemas.task;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public record TaskSubmissionAppealDTO(
        @Size(max = 1000, message = "Comment cannot exceed 1000 characters") String comment,
        @Nullable @Schema(example = "[\"file.jpg\"]", description = "Evidence files") List<MultipartFile> files) {

    @JsonIgnore
    @AssertTrue(message = "An appeal must include new evidence or a comment")
    public boolean isEvidenceOrCommentPresent() {
        boolean hasEvidence = files != null && files.stream().anyMatch(file -> file != null && !file.isEmpty());
        boolean hasComment = comment != null && !comment.isBlank();
        return hasEvidence || hasComment;
    }
}
