package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import java.util.List;

public interface PointMovementService {
    // Persiste un movimiento, se llama cuando se suman o restan puntos
    void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount)
            throws GroupNotFoundException;

    // Persiste un movimiento recibiendo la entidad Group ya resuelta (no lanza checked exception)
    void recordMovement(
            Group group, String username, PointMovementType type, String reason, String description, double amount);

    // Consulta el repositorio y mapea a DTO
    List<PointMovementDTO> getMovements(Long groupId, String username);
}
