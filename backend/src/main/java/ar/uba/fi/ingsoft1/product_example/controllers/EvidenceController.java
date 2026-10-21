package ar.uba.fi.ingsoft1.product_example.controllers;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtUserDetails;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.services.FileService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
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
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Evidence", description = "Operations related to evidence files")
public class EvidenceController {
    private final GroupService groupService;
    private final TaskService taskService;
    private final FileService fileService;

    public EvidenceController(GroupService groupService, TaskService taskService, FileService fileService) {
        this.groupService = groupService;
        this.taskService = taskService;
        this.fileService = fileService;
    }

    @GetMapping("/submissions/{submissionId}/evidence/{fileName}")
    @ApiResponses(
            value = {
                @ApiResponse(responseCode = "200", description = "Evidence file returned"),
                @ApiResponse(responseCode = "404", description = "Evidence file not found")
            })
    public ResponseEntity<Resource> getEvidence(
            @PathVariable Long submissionId,
            @PathVariable String fileName,
            @AuthenticationPrincipal JwtUserDetails userDetails)
            throws NoSuchEntityException, MissingPermissionsException {
        var groupId = taskService.getGroupIdForTask(taskService.getTaskIdForSubmission(submissionId));
        if (!groupService.groupMemberHasRole(groupId, userDetails.userId(), GroupRole.MEMBER))
            throw new MissingPermissionsException("User does not have permission to access this evidence");

        Path filePath = fileService
                .resolveFilepath("submissions/%d/evidence".formatted(submissionId), fileName)
                .orElseThrow(() -> new NoSuchEntityException(fileName));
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
