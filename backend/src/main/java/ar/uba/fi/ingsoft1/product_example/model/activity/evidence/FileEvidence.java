package ar.uba.fi.ingsoft1.product_example.model.activity.evidence;

public class FileEvidence implements Evidence {
    private final String url;

    public FileEvidence(String url) {
        this.url = url;
    }

    @Override
    public EvidenceType getType() {
        return EvidenceType.FILE;
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public boolean isValid() {
        return url != null && !url.isBlank();
    }
}
