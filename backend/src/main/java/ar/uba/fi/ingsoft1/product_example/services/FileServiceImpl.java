package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.FileStorageException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriUtils;

@Service
public class FileServiceImpl implements FileService {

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
    public String storeFile(MultipartFile file, String directory, String fileName) {
        Path directoryPath = resolveDirectory(directory);
        Path targetLocation = directoryPath.resolve(fileName).normalize();

        if (!targetLocation.startsWith(directoryPath)) {
            throw new FileStorageException("Invalid evidence file path");
        }

        try {
            Files.createDirectories(directoryPath);
            file.transferTo(targetLocation);
        } catch (IOException ex) {
            throw new FileStorageException("Could not store evidence file", ex);
        }

        return buildFileUrl(directory, fileName);
    }

    @Override
    public Optional<Path> resolveFilepath(String directory, String fileName) {
        if (fileName == null || fileName.isBlank()) return Optional.empty();

        Path directoryPath;
        try {
            directoryPath = resolveDirectory(directory);
        } catch (FileStorageException ex) {
            return Optional.empty();
        }

        Path filePath = directoryPath.resolve(fileName).normalize();
        if (!filePath.startsWith(directoryPath) || !Files.isRegularFile(filePath)) {
            return Optional.empty();
        }
        return Optional.of(filePath);
    }

    private Path resolveDirectory(String directory) {
        if (directory == null || directory.isBlank()) {
            throw new FileStorageException("Invalid evidence directory");
        }

        Path directoryPath = storageDirectory.resolve(directory).normalize();
        if (!directoryPath.startsWith(storageDirectory) || directoryPath.equals(storageDirectory)) {
            throw new FileStorageException("Invalid evidence directory");
        }
        return directoryPath;
    }

    private String buildFileUrl(String directory, String fileName) {
        String encodedDirectory = Arrays.stream(directory.split("/"))
                .filter(segment -> !segment.isBlank())
                .map(segment -> UriUtils.encodePathSegment(segment, StandardCharsets.UTF_8))
                .collect(Collectors.joining("/"));
        String encodedFileName = UriUtils.encodePathSegment(fileName, StandardCharsets.UTF_8);
        return contextPath + "/" + encodedDirectory + "/" + encodedFileName;
    }

    private static String normalizeContextPath(String contextPath) {
        if (contextPath == null || contextPath.isBlank() || contextPath.equals("/")) return "";
        String normalized = contextPath.startsWith("/") ? contextPath : "/" + contextPath;
        return normalized.endsWith("/") ? normalized.substring(0, normalized.length() - 1) : normalized;
    }
}
