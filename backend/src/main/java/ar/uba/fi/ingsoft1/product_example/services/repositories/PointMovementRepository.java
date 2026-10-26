package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointMovementRepository extends JpaRepository<PointMovement, Long> {
    List<PointMovement> findByGroupIdAndUsernameOrderByCreatedAtDesc(Long groupId, String username);
}
