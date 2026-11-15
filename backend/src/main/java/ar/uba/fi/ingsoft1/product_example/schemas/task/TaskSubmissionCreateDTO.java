package ar.uba.fi.ingsoft1.product_example.schemas.task;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.annotation.Nullable;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public record TaskSubmissionCreateDTO(
        @Schema(example = "This is a comment", description = "Evidence comment")
                @Size(max = 1000, message = "Comment cannot exceed 1000 characters")
                String comment,
        @Nullable @Schema(example = "[\"file.jpg\"]", description = "Evidence files") List<MultipartFile> files) {}
