package ar.uba.fi.ingsoft1.product_example.model.task;

import java.nio.file.Path;
import java.util.Set;

public enum EvidenceType implements EvidenceValidator {
    IMAGE("jpg", "jpeg", "png", "gif"),
    VIDEO("mp4", "avi", "mov", "wmv"),
    DOCUMENT("pdf", "doc", "docx"),
    NONE;

    private final Set<String> allowedExtensions;

    EvidenceType(String... allowedExtensions) {
        this.allowedExtensions = Set.of(allowedExtensions);
    }

    @Override
    public boolean isValidEvidence(Path evidenceFilepath) {
        String filename = evidenceFilepath.getFileName().toString();
        String extension = filename.substring(filename.lastIndexOf(".") + 1);
        return allowedExtensions.contains(extension);
    }
}
