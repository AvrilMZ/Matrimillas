package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class MonthlyAccountSummaryServiceImpl implements MonthlyAccountSummaryService {

    private final GroupMemberRepository groupMemberRepository;
    private final PointMovementRepository pointMovementRepository;
    private final GroupMemberSettlementRepository settlementRepository;
    private final PointMovementService pointMovementService;
    private final MonthlyAccountSummaryMailService mailService;

    @Scheduled(cron = "${app.points.monthly-summary-cron:0 0 0 1 * *}") // A las 00:00 todos los meses
    @Override
    public void sendMonthlyAccountSummaries() {
        YearMonth period = YearMonth.now().minusMonths(1);
        LocalDateTime periodStart = period.atDay(1).atStartOfDay();
        LocalDateTime periodEnd = period.plusMonths(1).atDay(1).atStartOfDay();

        for (GroupMember member : groupMemberRepository.findByActiveTrue()) {
            pointMovementService.expirePoints(member);

            double initialMovements = pointMovementRepository.sumAmountByMemberIdBefore(member.getId(), periodStart);
            double initialSettlements =
                    settlementRepository.sumPointsDeductedByMemberIdBefore(member.getId(), periodStart);
            double initialBalance = initialMovements - initialSettlements;

            List<PointMovement> movements =
                    pointMovementRepository.findByMember_IdAndCreatedAtGreaterThanEqualAndCreatedAtLessThan(
                            member.getId(), periodStart, periodEnd);

            double taskCredits = 0;
            double bonusCredits = 0;
            double transferCredits = 0;
            double rewardDebits = 0;
            double transferDebits = 0;
            double expirationDebits = 0;

            for (PointMovement movement : movements) {
                double amount = movement.getAmount();
                if (amount > 0) {
                    if (movement.getType() == PointMovementType.TASK) {
                        taskCredits += amount;
                    } else if (movement.getType() == PointMovementType.BONUS) {
                        bonusCredits += amount;
                    } else if (movement.getType() == PointMovementType.TRANSFER) {
                        transferCredits += amount;
                    }
                } else {
                    double debit = Math.abs(amount);
                    if (movement.getType() == PointMovementType.REWARD) {
                        rewardDebits += debit;
                    } else if (movement.getType() == PointMovementType.TRANSFER) {
                        transferDebits += debit;
                    } else if (movement.getType() == PointMovementType.EXPIRATION) {
                        expirationDebits += debit;
                    }
                }
            }

            double finalBalance = initialBalance
                    + taskCredits
                    + bonusCredits
                    + transferCredits
                    - rewardDebits
                    - transferDebits
                    - expirationDebits;

            mailService.sendSummary(
                    member.getUser().getEmail(),
                    member.getGroup().getName(),
                    period,
                    initialBalance,
                    taskCredits,
                    bonusCredits,
                    transferCredits,
                    rewardDebits,
                    transferDebits,
                    expirationDebits,
                    finalBalance);
        }
    }
}
