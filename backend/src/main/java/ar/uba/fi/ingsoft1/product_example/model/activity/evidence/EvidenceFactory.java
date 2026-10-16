package ar.uba.fi.ingsoft1.product_example.model.activity.evidence;

public class EvidenceFactory {

    private EvidenceFactory() {}

    public static Evidence create(EvidenceType type, String url) {
        if (type == null) {
            return new FileEvidence(url);
        }
        return switch (type) {
            case IMAGE -> new ImageEvidence(url);
            case AUDIO -> new AudioEvidence(url);
            case FILE -> new FileEvidence(url);
        };
    }
}
