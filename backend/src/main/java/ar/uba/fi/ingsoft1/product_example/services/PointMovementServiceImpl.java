package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.util.List;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PointMovementServiceImpl implements PointMovementService {

    private final PointMovementRepository pointMovementRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional
    @Override
    public void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount) {
        GroupMember member = groupMemberRepository
                .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                .orElseThrow(
                        () -> new NoSuchElementException("Member not found: " + username + " in group " + groupId));
        PointMovement movement = new PointMovement(member, type, reason, description, amount);
        pointMovementRepository.save(movement);
    }

    @Override
    public List<PointMovementDTO> getMovements(Long groupId, String username) {
        return pointMovementRepository
                .findByMember_Group_IdAndMember_User_UsernameOrderByCreatedAtDesc(groupId, username)
                .stream()
                .map(m -> new PointMovementDTO(
                        m.getId(), m.getType(), m.getReason(), m.getDescription(), m.getAmount(), m.getCreatedAt()))
                .toList();
    }
}
