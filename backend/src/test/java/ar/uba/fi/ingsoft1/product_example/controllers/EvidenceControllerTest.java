package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.services.FileService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = EvidenceController.class)
@Import({SecurityConfig.class, JwtService.class})
class EvidenceControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FileService fileService;

    @TempDir
    Path tempDirectory;

    @Test
    void downloadsEvidenceWithoutAuthentication() throws Exception {
        Path storedFile = tempDirectory.resolve("evidence.png");
        Files.write(storedFile, "content".getBytes());
        when(fileService.resolveFilepath("evidence.png")).thenReturn(Optional.of(storedFile));

        mockMvc.perform(get("/evidence/evidence.png"))
                .andExpectAll(
                        status().isOk(),
                        content().contentType(MediaType.IMAGE_PNG),
                        content().bytes("content".getBytes()),
                        header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"evidence.png\""));
    }

    @Test
    void missingEvidenceReturnsNotFound() throws Exception {
        when(fileService.resolveFilepath("missing.png")).thenReturn(Optional.empty());

        mockMvc.perform(get("/evidence/missing.png")).andExpect(status().isNotFound());
    }
}
