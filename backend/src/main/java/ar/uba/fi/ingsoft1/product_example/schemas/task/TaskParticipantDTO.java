package ar.uba.fi.ingsoft1.product_example.schemas.task;

import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import io.swagger.v3.oas.annotations.media.Schema;

public record TaskParticipantDTO(
        @Schema(description = "Username of the assigned group member") String username,
        @Schema(description = "Points awarded after the activity is completed") long pointsAwarded) {
    public TaskParticipantDTO(TaskParticipant participant) {
        this(participant.getParticipant().getUsername(), participant.getPointsAwarded());
    }
}
