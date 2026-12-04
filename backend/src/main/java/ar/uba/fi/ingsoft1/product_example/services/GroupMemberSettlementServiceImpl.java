package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupMemberSettlementServiceImpl implements GroupMemberSettlementService {

    private final PointMovementRepository pointMovementRepository;
    private final GroupMemberSettlementRepository settlementRepository;

    @Override
    public void settle(GroupMember member, GroupExitReason reason) {
        double balance = member.getBalance();
        double points = Math.max(0, balance);

        // The membership is ending: its balance is cleared whether it is positive or a debt.
        member.losePoints(balance);
        pointMovementRepository.clearRemainingPointsByMemberId(member.getId());
        settlementRepository.save(new GroupMemberSettlement(member, points, reason));
    }
}
