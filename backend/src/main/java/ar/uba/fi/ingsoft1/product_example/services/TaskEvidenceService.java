package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.InvalidEvidenceException;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.nio.file.Path;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
public class TaskEvidenceService {

    private final FileService fileService;

    public EvidenceType determineEvidenceType(MultipartFile file, Set<EvidenceType> allowedEvidenceTypes)
            throws InvalidEvidenceException {
        String originalFilename =
                StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());

        if (originalFilename.isBlank() || originalFilename.contains("..")) {
            throw new InvalidEvidenceException("Invalid evidence file name");
        }

        Path evidencePath = Path.of(originalFilename);
        return allowedEvidenceTypes.stream()
                .filter(type -> type.isValidEvidence(evidencePath))
                .findFirst()
                .orElseThrow(() -> new InvalidEvidenceException("Evidence file type is not accepted for this task"));
    }

    public String createEvidenceFilename(MultipartFile file, EvidenceType evidenceType)
            throws InvalidEvidenceException {
        String originalFilename =
                StringUtils.cleanPath(file.getOriginalFilename() == null ? "" : file.getOriginalFilename());

        if (originalFilename.isBlank() || originalFilename.contains("..")) {
            throw new InvalidEvidenceException("Invalid evidence file name");
        }
        if (!evidenceType.isValidEvidence(Path.of(originalFilename))) {
            throw new InvalidEvidenceException("File type is not valid for evidence type " + evidenceType.name());
        }

        String extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1);
        return UUID.randomUUID() + "." + extension;
    }

    public String storeEvidence(TaskSubmission submission, MultipartFile file, EvidenceType evidenceType)
            throws InvalidEvidenceException {
        String evidenceFilename = createEvidenceFilename(file, evidenceType);
        return fileService.storeFile(file, "submissions/%d/evidence".formatted(submission.getId()), evidenceFilename);
    }
}
