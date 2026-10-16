package ar.uba.fi.ingsoft1.product_example.model.activity.evidence;

public interface Evidence {
    EvidenceType getType();

    String getUrl();

    boolean isValid();
}
