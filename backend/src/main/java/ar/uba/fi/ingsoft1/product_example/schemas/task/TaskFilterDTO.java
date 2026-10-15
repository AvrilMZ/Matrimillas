package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.Optional;

@Schema(name = "TaskFilterDTO", description = "Optional filters for searching tasks in a group")
public record TaskFilterDTO(
        @Schema(description = "Text contained in the task title, matched case-insensitively", example = "kitchen")
                Optional<String> title,
        @Schema(description = "Task category name", example = "Chores") Optional<String> categoryName,
        @Schema(description = "Username of the task creator", example = "alice") Optional<String> creatorUsername,
        @Schema(description = "Task priority", example = "HIGH") Optional<TaskPriority> priority,
        @Schema(description = "Approval method", example = "ONE_REVIEWER_APPROVED")
                Optional<ApprovalMethod> approvalMethod,
        @Schema(description = "Required evidence type", example = "IMAGE") Optional<EvidenceType> evidenceType,
        @Schema(description = "Earliest due date, inclusive", format = "date-time") Optional<Instant> dueDateFrom,
        @Schema(description = "Latest due date, inclusive", format = "date-time") Optional<Instant> dueDateTo) {}
