package ar.uba.fi.ingsoft1.product_example.model.activity.evidence;

public class ImageEvidence implements Evidence {
    private final String url;

    public ImageEvidence(String url) {
        this.url = url;
    }

    @Override
    public EvidenceType getType() {
        return EvidenceType.IMAGE;
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public boolean isValid() {
        return url != null
                && !url.isBlank()
                && (url.endsWith(".png") || url.endsWith(".jpg") || url.endsWith(".jpeg") || url.contains("/images/"));
    }
}
