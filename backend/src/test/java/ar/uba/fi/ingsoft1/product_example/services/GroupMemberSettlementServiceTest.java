package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMemberSettlement;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberSettlementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

class GroupMemberSettlementServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long MEMBER_ID = 100L;

    private PointMovementRepository pointMovementRepository;
    private GroupMemberSettlementRepository settlementRepository;
    private GroupMemberSettlementService settlementService;

    private GroupMember member;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock();
        settlementRepository = mock();
        settlementService = new GroupMemberSettlementServiceImpl(pointMovementRepository, settlementRepository);

        User user = new User("member", "Member", "member@example.com", "password", UserRole.USER, null);
        Group group = new Group("Group", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = group.addMember(user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
    }

    @Test
    void settleClearsTheMembershipBalanceAndRecordsTheSettlement() {
        member.credit(50);

        settlementService.settle(member, GroupExitReason.VOLUNTARY_LEAVE);

        assertEquals(0.0, member.getBalance());
        ArgumentCaptor<GroupMemberSettlement> captor = ArgumentCaptor.forClass(GroupMemberSettlement.class);
        verify(settlementRepository).save(captor.capture());
        assertEquals(50.0, captor.getValue().getPointsDeducted());
        assertEquals(GroupExitReason.VOLUNTARY_LEAVE, captor.getValue().getReason());
        assertEquals(member, captor.getValue().getMember());
        verify(pointMovementRepository).clearRemainingPointsByMemberId(MEMBER_ID);
    }

    @Test
    void settleRecordsZeroPointsWithoutChangingAnEmptyBalance() {
        settlementService.settle(member, GroupExitReason.VOLUNTARY_LEAVE);

        assertEquals(0.0, member.getBalance());
        verify(settlementRepository).save(any(GroupMemberSettlement.class));
    }

    @Test
    void settleCancelsDebtAndRecordsZeroPoints() {
        member.losePoints(30);

        settlementService.settle(member, GroupExitReason.EXPULSION);

        assertEquals(0.0, member.getBalance());
        ArgumentCaptor<GroupMemberSettlement> captor = ArgumentCaptor.forClass(GroupMemberSettlement.class);
        verify(settlementRepository).save(captor.capture());
        assertEquals(0.0, captor.getValue().getPointsDeducted());
        assertEquals(GroupExitReason.EXPULSION, captor.getValue().getReason());
    }
}
