package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import io.swagger.v3.oas.annotations.media.Schema;

public record TaskParticipantDTO(
        @Schema(description = "Username of the assigned group member", requiredMode = Schema.RequiredMode.REQUIRED)
                String username,
        @Schema(description = "Display name of the assigned group member", requiredMode = Schema.RequiredMode.REQUIRED)
                String displayName,
        @Schema(
                        description = "Points awarded after the activity is completed",
                        requiredMode = Schema.RequiredMode.REQUIRED)
                double pointsAwarded) {
    public TaskParticipantDTO(TaskParticipant participant) {
        this(
                participant.getParticipant().getUser().getUsername(),
                participant.getParticipant().getUser().getDisplayName(),
                participant.getPointsAwarded());
    }
}
