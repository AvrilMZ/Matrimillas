package ar.uba.fi.ingsoft1.product_example.model.task;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

public enum EvidenceType implements EvidenceValidator {
    IMAGE("jpg", "jpeg", "png", "gif"),
    VIDEO("mp4", "avi", "mov", "wmv"),
    DOCUMENT("pdf", "doc", "docx");

    private final Set<String> allowedExtensions;

    EvidenceType(String... allowedExtensions) {
        this.allowedExtensions = Set.of(allowedExtensions);
    }

    @Override
    public boolean isValidEvidence(Path evidenceFilepath) {
        if (evidenceFilepath == null || evidenceFilepath.getFileName() == null) return false;

        String filename = evidenceFilepath.getFileName().toString();
        int extensionStart = filename.lastIndexOf('.');
        if (extensionStart < 0 || extensionStart == filename.length() - 1) return false;

        String extension = filename.substring(extensionStart + 1).toLowerCase(Locale.ROOT);
        return allowedExtensions.contains(extension);
    }
}
