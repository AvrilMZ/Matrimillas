package ar.uba.fi.ingsoft1.product_example.schemas.transfer;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;

@Schema(name = "TransferDTO", description = "A point transfer between two group members")
public record TransferDTO(
        @Schema(description = "Unique identifier of the transfer", example = "1") Long id,
        @Schema(description = "Group where the transfer happened", example = "1") Long groupId,
        @Schema(description = "Member who sent the points", example = "ana") String fromUsername,
        @Schema(description = "Member who received the points", example = "bob") String toUsername,
        @Schema(description = "Points transferred", example = "10") int amount,
        @Schema(description = "When the transfer happened", example = "2026-10-19T18:30:00") LocalDateTime createdAt) {}
