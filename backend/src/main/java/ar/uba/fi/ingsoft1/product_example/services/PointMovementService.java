package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import java.util.List;

public interface PointMovementService {
    // Persiste un movimiento, se llama cuando se suman o restan puntos
    void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount);

    // Consulta el repositorio y mapea a DTO
    List<PointMovementDTO> getMovements(Long groupId, String username);

    // Descuenta los puntos vencidos del miembro y registra el movimiento de vencimiento
    double expirePoints(GroupMember member);

    // Igual que expirePoints(GroupMember), buscando al miembro por grupo y username
    double expirePoints(long groupId, String username);

    // Puntos que todavía no vencieron, agrupados por fecha de vencimiento
    List<PointExpirationDTO> getUpcomingExpirations(GroupMember member);
}
