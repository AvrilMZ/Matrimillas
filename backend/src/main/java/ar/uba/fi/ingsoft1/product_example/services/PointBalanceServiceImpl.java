package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class PointBalanceServiceImpl implements PointBalanceService {

    private final GroupService groupService;
    private final GroupMemberSettlementService settlementService;
    private final PointMovementService pointMovementService;

    @Value("${app.points.expiring-soon:PT168H}")
    private Duration expiringSoonWindow = Duration.ofDays(7);

    @Override
    public PointBalanceDTO getBalance(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException {
        if (groupService.getGroupByIdForUser(groupId, userId).isEmpty()) {
            throw new GroupNotFoundException(groupId);
        }
        return getBalance(groupService.requireMember(groupId, userId));
    }

    @Override
    public PointBalanceDTO getBalance(GroupMember member) {
        pointMovementService.expirePoints(member);
        double balance = settlementService.calculateCurrentPoints(member);
        List<PointExpirationDTO> upcomingExpirations = pointMovementService.getUpcomingExpirations(member);

        LocalDateTime soonLimit = LocalDateTime.now().plus(expiringSoonWindow);
        double expiringSoonPoints = upcomingExpirations.stream()
                .filter(expiration -> !expiration.expiresAt().isAfter(soonLimit))
                .mapToDouble(PointExpirationDTO::amount)
                .sum();
        PointExpirationDTO nextExpiration = upcomingExpirations.isEmpty() ? null : upcomingExpirations.getFirst();

        return new PointBalanceDTO(
                balance,
                expiringSoonPoints,
                nextExpiration == null ? null : nextExpiration.expiresAt(),
                nextExpiration == null ? 0 : nextExpiration.amount(),
                upcomingExpirations);
    }
}
