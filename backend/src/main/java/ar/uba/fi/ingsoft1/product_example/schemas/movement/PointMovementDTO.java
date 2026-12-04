package ar.uba.fi.ingsoft1.product_example.schemas.movement;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import java.time.LocalDateTime;

public record PointMovementDTO(
        Long id,
        PointMovementType type,
        String reason,
        String description,
        double amount,
        LocalDateTime createdAt,
        LocalDateTime obtainedAt,
        LocalDateTime expiresAt) {

    public PointMovementDTO(
            Long id,
            PointMovementType type,
            String reason,
            String description,
            double amount,
            LocalDateTime createdAt) {
        this(id, type, reason, description, amount, createdAt, createdAt, null);
    }
}
