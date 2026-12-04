package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.common.ValidationPatterns;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

public record CreateTaskDTO(
        @Schema(
                        example = "Clean the kitchen",
                        description = "Task title between 3 and 64 characters",
                        minLength = 3,
                        maxLength = 64)
                @NotBlank(message = "Title is required")
                @Size(min = 3, max = 64, message = "Title must be between 3 and 64 characters")
                String title,
        // FIXME documented as optional because a primitive int is never required, but @Min(1) rejects omission
        @Schema(example = "2", minimum = "1", description = "Maximum number of members per submission")
                @Min(value = 1, message = "Maximum members per submission must be at least 1")
                Integer maxMembersPerSubmission,
        @Schema(
                        example = "1",
                        minimum = "1",
                        description = "Maximum number of participants. Defaults to 1, or to the number of selected "
                                + "participants if that is greater.")
                @Min(value = 1, message = "Maximum participants must be at least 1")
                Integer maxParticipants,
        @Schema(example = "2030-01-01", description = "Local date by which the task must be completed", format = "date")
                @NotNull(message = "Due date is required")
                LocalDate dueDate,
        @Schema(
                        example = "ONE_REVIEWER_APPROVED",
                        description = "Method used to approve task submissions. Only group admins can select "
                                + "NO_APPROVAL_NEEDED.")
                @NotNull(message = "Approval method is required")
                ApprovalMethod approvalMethod,
        @Schema(example = "HIGH", description = "Task priority") @NotNull(message = "Priority is required")
                TaskPriority priority,
        @Schema(
                        example = "[\"IMAGE\", \"VIDEO\"]",
                        description = "Evidence types accepted for a submission. Empty means no evidence is accepted.")
                List<EvidenceType> evidenceTypes,
        @Schema(
                        example = "true",
                        description = "Whether at least one evidence file is required when evidence types are set")
                Boolean evidenceRequired,
        @Schema(example = "MyCategory", description = "Category of the task")
                @Pattern(regexp = ValidationPatterns.ALPHANUMERIC, message = "Category name must be alphanumeric")
                @NotBlank(message = "Category is required")
                String categoryName,
        @Schema(example = "2", minimum = "1", description = "Value of the task. Defaults to 5.")
                @Min(value = 1, message = "Value must be at least 1")
                Long initialValue,
        @Schema(
                        example = "[\"johndoe123\"]",
                        description = "Usernames of group members to add as participants. Empty or omitted means "
                                + "the task starts with no participants.")
                List<@NotBlank(message = "Participant username cannot be blank") String> participantUsernames) {}
