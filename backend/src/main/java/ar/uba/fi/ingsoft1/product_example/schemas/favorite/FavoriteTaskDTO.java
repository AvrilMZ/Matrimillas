package ar.uba.fi.ingsoft1.product_example.schemas.favorite;

import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@Schema(
        name = "FavoriteTaskDTO",
        description = "A task marked as favorite by the member, with the data needed to create a new task from it")
public record FavoriteTaskDTO(
        @Schema(example = "1", description = "Identifier of the favorite task") long taskId,
        @Schema(example = "Lavar la ropa", description = "Task title") String title,
        @Schema(example = "Tareas del hogar", description = "Category of the task") String categoryName,
        @Schema(example = "1", description = "Maximum number of members per submission") int maxMembersPerSubmission,
        @Schema(example = "1", description = "Maximum number of participants") int maxParticipants,
        @Schema(example = "ONE_REVIEWER_APPROVED", description = "Approval method") ApprovalMethod approvalMethod,
        @Schema(example = "MEDIUM", description = "Task priority") TaskPriority priority,
        @Schema(
                        example = "[\"IMAGE\", \"VIDEO\"]",
                        description = "Evidence types accepted for a submission. Empty means no evidence is accepted.")
                List<EvidenceType> evidenceTypes,
        @Schema(example = "true", description = "Whether at least one evidence file is required")
                boolean evidenceRequired,
        @Schema(example = "5", description = "Current value of the task") double averageValuation) {}
