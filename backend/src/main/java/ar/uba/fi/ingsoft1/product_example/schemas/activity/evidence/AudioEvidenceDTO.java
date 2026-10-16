package ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence;

import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(name = "AudioEvidenceDTO", description = "Evidence in audio format")
public record AudioEvidenceDTO(
        @Schema(description = "Type of evidence", example = "AUDIO") EvidenceType type,
        @Schema(description = "URL of the attached voice message", example = "https://example.com/audios/evidence.mp3")
                @NotBlank(message = "Voice message URL cannot be empty")
                String url)
        implements EvidenceDTO {

    public AudioEvidenceDTO(String url) {
        this(EvidenceType.AUDIO, url);
    }
}
