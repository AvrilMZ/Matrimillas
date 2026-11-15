package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public record ModifyTaskDTO(
        @Schema(
                        example = "Clean the kitchen",
                        description = "Task title between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64)
                Optional<@Size(min = 3, max = 64, message = "Title must be between 3 and 64 characters") String> title,
        @Schema(example = "2", minimum = "1", description = "Maximum number of members per submission")
                Optional<@Min(value = 1, message = "Maximum members per submission must be at least 1") Integer>
                        maxMembersPerSubmission,
        @Schema(example = "2030-01-01", description = "Local date by which the task must be completed", format = "date")
                Optional<LocalDate> dueDate,
        @Schema(example = "ONE_REVIEWER_APPROVED", description = "Method used to approve task submissions")
                Optional<ApprovalMethod> approvalMethod,
        @Schema(example = "HIGH", description = "Task priority") Optional<TaskPriority> priority,
        @Schema(
                        example = "[\"IMAGE\", \"VIDEO\"]",
                        description = "Evidence types accepted for a submission. Empty means no evidence is accepted.")
                Optional<List<EvidenceType>> evidenceTypes,
        @Schema(
                        example = "true",
                        description = "Whether at least one evidence file is required when evidence types are set")
                Optional<Boolean> evidenceRequired,
        @Schema(example = "MyCategory", description = "Category of the task")
                Optional<
                                @Pattern(
                                        regexp = ValidationPatterns.ALPHANUMERIC,
                                        message = "Category name must be alphanumeric")
                                String>
                        categoryName) {}
