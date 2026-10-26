package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PointMovementServiceImpl implements PointMovementService {

    private final PointMovementRepository pointMovementRepository;
    private final GroupRepository groupRepository;

    @Transactional
    @Override
    public void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount)
            throws GroupNotFoundException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        recordMovement(group, username, type, reason, description, amount);
    }

    @Transactional
    @Override
    public void recordMovement(
            Group group, String username, PointMovementType type, String reason, String description, double amount) {
        PointMovement movement = new PointMovement(group, username, type, reason, description, amount);
        pointMovementRepository.save(movement);
    }

    @Override
    public List<PointMovementDTO> getMovements(Long groupId, String username) {
        return pointMovementRepository.findByGroupIdAndUsernameOrderByCreatedAtDesc(groupId, username).stream()
                .map(m -> new PointMovementDTO(
                        m.getId(), m.getType(), m.getReason(), m.getDescription(), m.getAmount(), m.getCreatedAt()))
                .toList();
    }
}
