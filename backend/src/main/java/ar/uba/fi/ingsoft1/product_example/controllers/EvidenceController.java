package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.services.FileService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.nio.file.Path;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Evidence", description = "Operations related to evidence files")
public class EvidenceController {

    private final FileService fileService;

    public EvidenceController(FileService fileService) {
        this.fileService = fileService;
    }

    @GetMapping("/evidence/{fileName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Evidence file returned"),
                @ApiResponse(responseCode = "404", description = "Evidence file not found")
            })
    public ResponseEntity<Resource> getEvidence(@PathVariable String fileName) throws NoSuchEntityException {
        Path filePath = fileService.resolveFilepath(fileName).orElseThrow(() -> new NoSuchEntityException(fileName));
        Resource resource = new FileSystemResource(filePath);
        MediaType contentType = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);

        return ResponseEntity.ok()
                .contentType(contentType)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(fileName).build().toString())
                .body(resource);
    }
}
