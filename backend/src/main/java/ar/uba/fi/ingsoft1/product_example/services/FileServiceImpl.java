package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.FileStorageException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

@Service
public class FileServiceImpl implements FileService {

    private static final String EVIDENCE_PATH = "/evidence";

    private final Path storageDirectory;
    private final String contextPath;

    public FileServiceImpl(
            @Value(
                            "${app.evidence.storage-directory:${app.file.storage-directory:${file.storage.directory:./uploads}}}")
                    String storageDirectory,
            @Value("${server.servlet.context-path:}") String contextPath) {
        this.storageDirectory = Paths.get(storageDirectory).toAbsolutePath().normalize();
        this.contextPath = normalizeContextPath(contextPath);
    }

    @Override
    public String storeFile(MultipartFile file, String fileName) {
        Path targetLocation = storageDirectory.resolve(fileName).normalize();

        if (!targetLocation.startsWith(storageDirectory)) {
            throw new FileStorageException("Invalid evidence file path");
        }

        try {
            Files.createDirectories(storageDirectory);
            file.transferTo(targetLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not store evidence file", ex);
        }

        return buildFileUrl(fileName);
    }

    @Override
    public Optional<Path> resolveFilepath(String fileName) {
        if (fileName == null || fileName.isBlank()) return Optional.empty();

        Path filePath = storageDirectory.resolve(fileName).normalize();
        if (!filePath.startsWith(storageDirectory) || !Files.isRegularFile(filePath)) {
            return Optional.empty();
        }
        return Optional.of(filePath);
    }

    private String buildFileUrl(String fileName) {
        String encodedFileName = UriUtils.encodePathSegment(fileName, StandardCharsets.UTF_8);
        return contextPath + EVIDENCE_PATH + "/" + encodedFileName;
    }

    private static String normalizeContextPath(String contextPath) {
        if (contextPath == null || contextPath.isBlank() || contextPath.equals("/")) return "";
        String normalized = contextPath.startsWith("/") ? contextPath : "/" + contextPath;
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }
}
