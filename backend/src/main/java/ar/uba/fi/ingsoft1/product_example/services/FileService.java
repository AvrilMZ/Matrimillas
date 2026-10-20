package ar.uba.fi.ingsoft1.product_example.services;

import java.nio.file.Path;
import java.util.Optional;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    /**
     * Stores an evidence file under the configured storage directory.
     *
     * @param file the uploaded file
     * @param fileName the name to use for the stored file
     * @return the public URL where the file can be downloaded
     */
    String storeFile(MultipartFile file, String fileName);

    /**
     * Resolves a stored evidence file by its file name.
     *
     * @param fileName the name of the stored file
     * @return the file path when it exists and belongs to the storage directory
     */
    Optional<Path> resolveFilepath(String fileName);
}
