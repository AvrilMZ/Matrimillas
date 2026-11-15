package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupMemberSettlementServiceImpl implements GroupMemberSettlementService {

    private final PointMovementRepository pointMovementRepository;
    private final GroupMemberSettlementRepository settlementRepository;

    @Autowired(required = false)
    private PointMovementService pointMovementService;

    @Override
    public double calculateCurrentPoints(GroupMember member) {
        if (pointMovementService != null) {
            pointMovementService.expirePoints(member);
        }

        double movements = pointMovementRepository.sumAmountByGroupIdAndMemberUserId(
                member.getGroup().getId(), member.getUser().getId());
        double settled = settlementRepository.sumPointsDeductedByMemberId(member.getId());

        return movements - settled;
    }

    @Override
    public void settle(GroupMember member, double points, GroupExitReason reason) {
        if (points < 0) {
            throw new IllegalArgumentException("Settled points cannot be negative");
        }

        if (points > 0) {
            member.getUser().losePoints(points);
        }

        pointMovementRepository.clearRemainingPointsByMemberId(member.getId());
        settlementRepository.save(new GroupMemberSettlement(member, points, reason));
    }
}
