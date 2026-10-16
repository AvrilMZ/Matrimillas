package ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence;

import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "ImageEvidenceDTO", description = "Evidence in image format")
public record ImageEvidenceDTO(
        @Schema(description = "Type of evidence", example = "IMAGE") EvidenceType type,
        @Schema(description = "URL of the attached image", example = "https://example.com/images/evidence.png")
                @NotBlank(message = "The image URL cannot be empty")
                String url)
        implements EvidenceDTO {

    public ImageEvidenceDTO(String url) {
        this(EvidenceType.IMAGE, url);
    }
}
