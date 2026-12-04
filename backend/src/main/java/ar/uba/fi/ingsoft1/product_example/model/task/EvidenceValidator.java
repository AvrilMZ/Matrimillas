package ar.uba.fi.ingsoft1.product_example.model.task;

import java.nio.file.Path;

public interface EvidenceValidator {
    boolean isValidEvidence(Path evidenceFilepath);
}
