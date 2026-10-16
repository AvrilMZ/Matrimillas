package ar.uba.fi.ingsoft1.product_example.model.activity.evidence;

public class AudioEvidence implements Evidence {
    private final String url;

    public AudioEvidence(String url) {
        this.url = url;
    }

    @Override
    public EvidenceType getType() {
        return EvidenceType.AUDIO;
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public boolean isValid() {
        return url != null
                && !url.isBlank()
                && (url.endsWith(".mp3") || url.endsWith(".wav") || url.endsWith(".ogg") || url.contains("/audios/"));
    }
}
