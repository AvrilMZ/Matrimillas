package ar.uba.fi.ingsoft1.product_example.schemas.task;

import io.swagger.v3.oas.annotations.media.Schema;

public record TaskParticipantDTO(
        @Schema(description = "Username of the group member to assign; omitted to assign yourself")
        String username) {}
