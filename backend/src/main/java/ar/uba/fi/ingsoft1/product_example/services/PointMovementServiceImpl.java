package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class PointMovementServiceImpl implements PointMovementService {

    private final PointMovementRepository pointMovementRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final PointsValidityPolicy pointsValidityPolicy;

    @Autowired(required = false)
    private GroupMemberSettlementRepository settlementRepository;

    @Autowired(required = false)
    private PointExpirationNoticeMailService pointExpirationNoticeMailService;

    @Value("${app.points.expiring-soon:PT168H}")
    private Duration pointsExpiringSoon = Duration.ofHours(168);

    @Transactional
    @Override
    public void recordMovement(
            Long groupId, String username, PointMovementType type, String reason, String description, double amount) {
        GroupMember member = findMember(groupId, username);
        recordMovement(member, type, reason, description, amount);
    }

    @Transactional
    @Override
    public List<PointMovementDTO> getMovements(Long groupId, String username) {
        groupMemberRepository
                .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                .ifPresent(this::expirePoints);

        return pointMovementRepository
                .findByMember_Group_IdAndMember_User_UsernameOrderByCreatedAtDesc(groupId, username)
                .stream()
                .map(m -> new PointMovementDTO(
                        m.getId(),
                        m.getType(),
                        m.getReason(),
                        m.getDescription(),
                        m.getAmount(),
                        m.getCreatedAt(),
                        m.getObtainedAt(),
                        m.getExpiresAt()))
                .toList();
    }

    @Transactional
    @Override
    public double expirePoints(GroupMember member) {
        LocalDateTime now = LocalDateTime.now();
        List<PointMovement> expiredLots = pointMovementRepository.findExpiredLotsByMemberId(member.getId(), now);
        if (expiredLots.isEmpty()) {
            return 0;
        }

        double expiredRemaining = expiredLots.stream()
                .mapToDouble(PointMovement::getRemainingAmount)
                .sum();
        expiredLots.forEach(lot -> lot.setRemainingAmount(0));

        // Los puntos ya utilizados o liquidados no pueden caducar dos veces.
        // Del saldo del usuario solo se descuenta la parte de los lotes caducados que aún respalda un saldo positivo.
        double expirable = Math.min(expiredRemaining, Math.max(currentBalance(member), 0));
        if (expirable > 0) {
            PointMovement expiration = new PointMovement(
                    member,
                    PointMovementType.EXPIRATION,
                    "Vencimiento",
                    expirable + " expired points were removed from your balance.",
                    -expirable,
                    now,
                    null);
            pointMovementRepository.save(expiration);
            member.getUser().losePoints(expirable);
        }

        return expirable;
    }

    @Transactional
    @Override
    public double expirePoints(long groupId, String username) {
        return expirePoints(findMember(groupId, username));
    }

    @Transactional
    @Override
    public List<PointExpirationDTO> getUpcomingExpirations(GroupMember member) {
        List<PointMovement> lots =
                pointMovementRepository.findAvailableLotsByMemberId(member.getId(), LocalDateTime.now());
        if (lots.isEmpty()) {
            return List.of();
        }

        double balanceLeft = Math.max(currentBalance(member), 0);
        Map<LocalDateTime, Double> amountsByDate = new LinkedHashMap<>();
        for (PointMovement lot : lots) {
            if (balanceLeft <= 0) {
                break;
            }
            double amount = Math.min(lot.getRemainingAmount(), balanceLeft);
            if (amount > 0) {
                amountsByDate.merge(lot.getExpiresAt(), amount, Double::sum);
                balanceLeft -= amount;
            }
        }

        List<PointExpirationDTO> expirations = new ArrayList<>();
        amountsByDate.forEach((expiresAt, amount) -> expirations.add(new PointExpirationDTO(expiresAt, amount)));
        return expirations;
    }

    @Scheduled(cron = "${app.points.expiration-cron:0 0 * * * *}")
    @Transactional
    public void expirePointsForAllMembers() {
        for (GroupMember member : groupMemberRepository.findByActiveTrue()) {
            expirePoints(member);
        }
    }

    @Scheduled(cron = "${app.points.expiration-notice-cron:0 0 9 * * *}")
    @Transactional
    public void notifyExpiringPoints() {
        notifyExpiringPointsForAllMembers();
    }

    @Transactional
    public void notifyExpiringPointsForAllMembers() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime soonLimit = now.plus(pointsExpiringSoon);
        List<PointMovement> pendingLots = pointMovementRepository.findPendingExpirationNoticeLots(now, soonLimit);
        if (pendingLots.isEmpty() || pointExpirationNoticeMailService == null) {
            return;
        }

        Map<GroupMember, Map<LocalDateTime, List<PointMovement>>> lotsByMemberAndDate = new LinkedHashMap<>();
        for (PointMovement lot : pendingLots) {
            lotsByMemberAndDate
                    .computeIfAbsent(lot.getMember(), ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(lot.getExpiresAt(), ignored -> new ArrayList<>())
                    .add(lot);
        }

        for (Map.Entry<GroupMember, Map<LocalDateTime, List<PointMovement>>> memberEntry :
                lotsByMemberAndDate.entrySet()) {
            GroupMember member = memberEntry.getKey();
            for (Map.Entry<LocalDateTime, List<PointMovement>> dateEntry :
                    memberEntry.getValue().entrySet()) {
                LocalDateTime expiresAt = dateEntry.getKey();
                List<PointMovement> lots = dateEntry.getValue();
                double amount = lots.stream()
                        .mapToDouble(PointMovement::getRemainingAmount)
                        .sum();
                if (amount <= 0) {
                    continue;
                }
                pointExpirationNoticeMailService.sendNotice(
                        member.getUser().getEmail(), member.getGroup().getName(), amount, expiresAt);
                lots.forEach(lot -> lot.setExpirationNoticeSentAt(now));
            }
        }
    }

    public void notifyPointsExpiringSoon() {
        notifyExpiringPointsForAllMembers();
    }

    public void notifyPointsExpiringSoonForAllMembers() {
        notifyExpiringPointsForAllMembers();
    }

    public void sendExpirationNotices() {
        notifyExpiringPointsForAllMembers();
    }

    public void sendExpiringPointsNotices() {
        notifyExpiringPointsForAllMembers();
    }

    public void processExpiringPointsNotifications() {
        notifyExpiringPointsForAllMembers();
    }

    private PointMovement recordMovement(
            GroupMember member, PointMovementType type, String reason, String description, double amount) {
        LocalDateTime now = LocalDateTime.now();

        if (amount > 0) {
            Duration validity = pointsValidityPolicy.validityFor(member.getGroup());
            PointMovement movement = new PointMovement(member, type, reason, description, amount, now, validity);
            return pointMovementRepository.save(movement);
        }

        expirePoints(member);
        consumePoints(member, Math.abs(amount), now);
        PointMovement movement = new PointMovement(member, type, reason, description, amount, now, null);
        return pointMovementRepository.save(movement);
    }

    private void consumePoints(GroupMember member, double amount, LocalDateTime now) {
        if (amount <= 0) {
            return;
        }

        double pending = amount;
        for (PointMovement lot : pointMovementRepository.findAvailableLotsByMemberId(member.getId(), now)) {
            if (pending <= 0) {
                break;
            }
            double consumed = Math.min(lot.getRemainingAmount(), pending);
            lot.setRemainingAmount(lot.getRemainingAmount() - consumed);
            pending -= consumed;
        }
    }

    private double currentBalance(GroupMember member) {
        double movements = pointMovementRepository.sumAmountByGroupIdAndMemberUserId(
                member.getGroup().getId(), member.getUser().getId());
        double settled =
                settlementRepository == null ? 0 : settlementRepository.sumPointsDeductedByMemberId(member.getId());
        return movements - settled;
    }

    private GroupMember findMember(long groupId, String username) {
        return groupMemberRepository
                .findByGroupIdAndUsernameAndActiveTrue(groupId, username)
                .orElseThrow(
                        () -> new NoSuchElementException("Member not found: " + username + " in group " + groupId));
    }
}
