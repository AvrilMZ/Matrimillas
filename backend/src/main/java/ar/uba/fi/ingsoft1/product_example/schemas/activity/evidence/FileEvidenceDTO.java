package ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence;

import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "FileEvidenceDTO", description = "Evidence in generic file format")
public record FileEvidenceDTO(
        @Schema(description = "Type of evidence", example = "FILE") EvidenceType type,
        @Schema(description = "URL of the attached file", example = "https://example.com/files/document.pdf")
                @NotBlank(message = "File URL cannot be empty")
                String url)
        implements EvidenceDTO {

    public FileEvidenceDTO(String url) {
        this(EvidenceType.FILE, url);
    }
}
