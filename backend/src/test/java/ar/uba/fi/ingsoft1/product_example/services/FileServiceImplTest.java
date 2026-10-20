package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ar.uba.fi.ingsoft1.product_example.common.exception.FileStorageException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FileServiceImplTest {

    @TempDir
    Path storageDirectory;

    @Test
    void storesFileUnderConfiguredDirectory() {
        var fileService = new FileServiceImpl(storageDirectory.toString());
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var storedPath = Path.of(fileService.storeFile(file, "stored-evidence.png"));

        assertEquals(storageDirectory.resolve("stored-evidence.png"), storedPath);
        assertTrue(Files.exists(storedPath));
    }

    @Test
    void createsStorageDirectoryWhenMissing() {
        var directory = storageDirectory.resolve("nested");
        var fileService = new FileServiceImpl(directory.toString());
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var storedPath = Path.of(fileService.storeFile(file, "stored-evidence.png"));

        assertTrue(Files.exists(storedPath));
        assertTrue(Files.isDirectory(directory));
    }

    @Test
    void rejectsFileNamesOutsideStorageDirectory() {
        var fileService = new FileServiceImpl(storageDirectory.toString());
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(FileStorageException.class, () -> fileService.storeFile(file, "../escaped.png"));
    }
}
