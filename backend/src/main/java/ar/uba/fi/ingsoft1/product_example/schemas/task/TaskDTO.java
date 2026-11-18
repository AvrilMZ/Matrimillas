package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record TaskDTO(
        @Schema(example = "1", description = "Unique identifier of the task") @NotBlank(message = "Task ID is required")
                long taskId,
        @Schema(example = "ACTIVE", description = "Current task status") @NotNull(message = "Status is required")
                TaskStatus status,
        @Schema(
                        example = "Clean the kitchen",
                        description = "Task title between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64)
                @NotBlank(message = "Title is required")
                @Size(min = 3, max = 64, message = "Title must be between 3 and 64 characters")
                String title,
        @Schema(example = "2", minimum = "1", description = "Maximum number of members per submission")
                @Min(value = 1, message = "Maximum members per submission must be at least 1")
                int maxMembersPerSubmission,
        @Schema(
                        example = "1",
                        minimum = "1",
                        description = "Maximum number of participants, including the creator",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                @Min(value = 1, message = "Maximum participants must be at least 1")
                int maxParticipants,
        @Schema(
                        description = "Members assigned to the task and their awarded points",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                @NotNull(message = "Participants are required")
                List<TaskParticipantDTO> participants,
        @Schema(description = "Username of the activity creator") @NotBlank(message = "Creator username is required")
                String creatorUsername,
        @Schema(example = "2030-01-01", description = "Local date by which the task must be completed", format = "date")
                @NotNull(message = "Due date is required")
                LocalDate dueDate,
        @Schema(example = "ONE_REVIEWER_APPROVED", description = "Method used to approve task submissions")
                @NotNull(message = "Approval method is required")
                ApprovalMethod approvalMethod,
        @Schema(example = "HIGH", description = "Task priority") @NotNull(message = "Priority is required")
                TaskPriority priority,
        @Schema(
                        example = "[\"IMAGE\", \"VIDEO\"]",
                        description = "Evidence types accepted for a submission. Empty means no evidence is accepted.",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                @NotNull(message = "Evidence types are required")
                List<EvidenceType> evidenceTypes,
        @Schema(
                        example = "true",
                        description = "Whether at least one evidence file is required when evidence types are set",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                boolean evidenceRequired,
        @Schema(example = "MyCategory", description = "Category of the task")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Category name must be alphanumeric")
                @NotBlank(message = "Category is required")
                String categoryName,
        @Schema(example = "kupitinchi", description = "The name of the user who created the task")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Name must be alphanumeric")
                @NotBlank(message = "creator is required")
                String creator,
        @Schema(example = "5", description = "Value of the task")
                @Min(value = 0, message = "Initial value must be a non-negative integer")
                @NotBlank
                double averageValuation,
        @Schema(description = "Preview of the bonus points the task would award if submitted today")
                @NotNull(message = "Bonus preview is required")
                TaskBonusPreviewDTO bonusPreview) {}
