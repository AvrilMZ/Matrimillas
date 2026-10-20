package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.FileStorageException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileServiceImpl implements FileService {

    private final Path storageDirectory;

    public FileServiceImpl(
            @Value(
                            "${app.evidence.storage-directory:${app.file.storage-directory:${file.storage.directory:./uploads}}}")
                    String storageDirectory) {
        this.storageDirectory = Paths.get(storageDirectory).toAbsolutePath().normalize();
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

        return targetLocation.toString();
    }
}
