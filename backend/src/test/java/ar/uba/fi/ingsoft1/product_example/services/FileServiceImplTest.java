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

    private static final String SUBMISSION_ID = "42";
    private static final String SUBMISSION_DIRECTORY = "submissions/42/evidence";

    @TempDir
    Path storageDirectory;

    @Test
    void storesFileUnderDirectoryEncodingSubmissionId() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "/api");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var url = fileService.storeFile(file, SUBMISSION_DIRECTORY, "stored-evidence.png");

        assertEquals("/api/submissions/42/evidence/stored-evidence.png", url);
        assertTrue(Files.exists(storageDirectory.resolve(SUBMISSION_DIRECTORY).resolve("stored-evidence.png")));
    }

    @Test
    void createsSubmissionDirectoryWhenMissing() {
        var directory = storageDirectory.resolve("nested");
        var fileService = new FileServiceImpl(directory.toString(), "");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        var url = fileService.storeFile(file, SUBMISSION_DIRECTORY, "stored-evidence.png");

        assertEquals("/submissions/42/evidence/stored-evidence.png", url);
        assertTrue(Files.exists(directory.resolve(SUBMISSION_DIRECTORY).resolve("stored-evidence.png")));
        assertTrue(Files.isDirectory(directory.resolve(SUBMISSION_DIRECTORY)));
    }

    @Test
    void rejectsFileNamesOutsideSubmissionDirectoryOnStore() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(
                FileStorageException.class, () -> fileService.storeFile(file, SUBMISSION_DIRECTORY, "../escaped.png"));
    }

    @Test
    void rejectsDirectoriesOutsideStorageDirectoryOnStore() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");
        var file = new MockMultipartFile("file", "evidence.png", "image/png", "content".getBytes());

        assertThrows(FileStorageException.class, () -> fileService.storeFile(file, "../escaped", "evidence.png"));
    }

    @Test
    void loadsStoredFile() throws Exception {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");
        Path submissionDirectory = storageDirectory.resolve(SUBMISSION_DIRECTORY);
        Files.createDirectories(submissionDirectory);
        Path storedFile = submissionDirectory.resolve("stored-evidence.png");
        Files.write(storedFile, "content".getBytes());

        var loadedFile = fileService.resolveFilepath(SUBMISSION_DIRECTORY, "stored-evidence.png");

        assertEquals(storedFile, loadedFile.orElseThrow());
    }

    @Test
    void doesNotLoadMissingFile() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");

        assertTrue(
                fileService.resolveFilepath(SUBMISSION_DIRECTORY, "missing.png").isEmpty());
    }

    @Test
    void doesNotLoadFilesOutsideSubmissionDirectory() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");

        assertTrue(fileService
                .resolveFilepath(SUBMISSION_DIRECTORY, "../escaped.png")
                .isEmpty());
    }

    @Test
    void doesNotLoadFilesFromOutsideStorageDirectory() {
        var fileService = new FileServiceImpl(storageDirectory.toString(), "");

        assertTrue(fileService.resolveFilepath("../escaped", "evidence.png").isEmpty());
    }
}
