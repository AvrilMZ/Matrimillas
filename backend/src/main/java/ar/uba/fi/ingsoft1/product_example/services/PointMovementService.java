package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import java.util.List;

public interface PointMovementService {
    // Persiste un movimiento, se llama cuando se suman o restan puntos
    void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount);

    // Consulta el repositorio y mapea a DTO
    List<PointMovementDTO> getMovements(Long groupId, String username);
}
