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
        var fileService = new FileServiceImpl(storageDirectory.toString(), "/api");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var url = fileService.storeFile(file, "stored-evidence.png");

        assertEquals("/api/evidence/stored-evidence.png", url);
        assertTrue(Files.exists(storageDirectory.resolve("stored-evidence.png")));
    }

    @Test
    void createsStorageDirectoryWhenMissing() {
        var directory = storageDirectory.resolve("nested");
        var fileService = new FileServiceImpl(directory.toString(), "");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var url = fileService.storeFile(file, "stored-evidence.png");

        assertEquals("/evidence/stored-evidence.png", url);
        assertTrue(Files.exists(directory.resolve("stored-evidence.png")));
        assertTrue(Files.isDirectory(directory));
    }

    @Test
    void rejectsFileNamesOutsideStorageDirectoryOnStore() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(FileStorageException.class, () -> fileService.storeFile(file, "../escaped.png"));
    }

    @Test
    void loadsStoredFile() throws Exception {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");
        Path storedFile = storageDirectory.resolve("stored-evidence.png");
        Files.write(storedFile, "content".getBytes());

        var loadedFile = fileService.resolveFilepath("stored-evidence.png");

        assertEquals(storedFile, loadedFile.orElseThrow());
    }

    @Test
    void doesNotLoadMissingFile() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");

        assertTrue(fileService.resolveFilepath("missing.png").isEmpty());
    }

    @Test
    void doesNotLoadFilesOutsideStorageDirectory() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");

        assertTrue(fileService.resolveFilepath("../escaped.png").isEmpty());
    }
}
