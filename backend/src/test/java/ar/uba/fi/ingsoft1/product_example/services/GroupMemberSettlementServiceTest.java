package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
    private static final Long USER_ID = 10L;
    private static final Long MEMBER_ID = 100L;

    private PointMovementRepository pointMovementRepository;
    private GroupMemberSettlementRepository settlementRepository;
    private GroupMemberSettlementService settlementService;

    private User user;
    private GroupMember member;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock();
        settlementRepository = mock();
        settlementService = new GroupMemberSettlementServiceImpl(pointMovementRepository, settlementRepository);

        user = new User("member", "Member", "member@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        Group group = new Group("Group", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = group.addMember(user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
    }

    @Test
    void calculateCurrentPointsUsesMovementsWhenNothingWasSettled() {
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(30.0);
        when(settlementRepository.sumPointsDeductedByMemberId(MEMBER_ID)).thenReturn(0.0);

        assertEquals(30.0, settlementService.calculateCurrentPoints(member));
    }

    @Test
    void calculateCurrentPointsSubtractsPreviousSettlements() {
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(40.0);
        when(settlementRepository.sumPointsDeductedByMemberId(MEMBER_ID)).thenReturn(30.0);

        assertEquals(10.0, settlementService.calculateCurrentPoints(member));
    }

    @Test
    void settleDeductsPointsAndRecordsTheSettlement() {
        user.credit(50);

        settlementService.settle(member, 30.0, GroupExitReason.VOLUNTARY_LEAVE);

        assertEquals(20.0, user.getBalance());
        ArgumentCaptor<GroupMemberSettlement> captor = ArgumentCaptor.forClass(GroupMemberSettlement.class);
        verify(settlementRepository).save(captor.capture());
        assertEquals(30.0, captor.getValue().getPointsDeducted());
        assertEquals(GroupExitReason.VOLUNTARY_LEAVE, captor.getValue().getReason());
        assertEquals(member, captor.getValue().getMember());
    }

    @Test
    void settleRecordsZeroPointsWithoutChangingBalance() {
        settlementService.settle(member, 0.0, GroupExitReason.VOLUNTARY_LEAVE);

        assertEquals(0.0, user.getBalance());
        verify(settlementRepository).save(any(GroupMemberSettlement.class));
    }

    @Test
    void settleRejectsNegativePoints() {
        assertThrows(
                IllegalArgumentException.class,
                () -> settlementService.settle(member, -1.0, GroupExitReason.VOLUNTARY_LEAVE));

        verify(settlementRepository, never()).save(any(GroupMemberSettlement.class));
    }
}
