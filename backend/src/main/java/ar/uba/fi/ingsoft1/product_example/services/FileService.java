package ar.uba.fi.ingsoft1.product_example.services;

import java.nio.file.Path;
import java.util.Optional;
import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    /**
     * Stores an evidence file under the given directory inside the configured storage directory.
     *
     * @param file the uploaded file
     * @param directory the directory, relative to the storage directory, where the file is stored
     * @param fileName the name to use for the stored file
     * @return the public URL where the file can be downloaded
     */
    String storeFile(MultipartFile file, String directory, String fileName);

    /**
     * Resolves a stored evidence file by its directory and file name.
     *
     * @param directory the directory, relative to the storage directory, where the file is stored
     * @param fileName the name of the stored file
     * @return the file path when it exists and belongs to the storage directory
     */
    Optional<Path> resolveFilepath(String directory, String fileName);
}
