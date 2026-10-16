package ar.uba.fi.ingsoft1.product_example.schemas.activity.evidence;

import ar.uba.fi.ingsoft1.product_example.model.activity.evidence.EvidenceType;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.EXISTING_PROPERTY,
        property = "type",
        visible = true)
@JsonSubTypes({
    @JsonSubTypes.Type(value = ImageEvidenceDTO.class, name = "IMAGE"),
    @JsonSubTypes.Type(value = AudioEvidenceDTO.class, name = "AUDIO"),
    @JsonSubTypes.Type(value = FileEvidenceDTO.class, name = "FILE")
})
public interface EvidenceDTO {
    EvidenceType type();

    String url();
}
