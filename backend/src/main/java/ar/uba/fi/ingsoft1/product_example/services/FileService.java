package ar.uba.fi.ingsoft1.product_example.services;

import org.springframework.web.multipart.MultipartFile;

public interface FileService {
    /**
     * Stores an evidence file under the configured storage directory.
     *
     * @param file the uploaded file
     * @param fileName the name to use for the stored file
     * @return the location where the file was stored
     */
    String storeFile(MultipartFile file, String fileName);
}
