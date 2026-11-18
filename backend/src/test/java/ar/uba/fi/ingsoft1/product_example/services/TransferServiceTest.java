package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.transfer.PointTransfer;
import ar.uba.fi.ingsoft1.product_example.model.transfer.SelfTransferException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.transfer.TransferDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointTransferRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-98: Direct point transfer between members
 * SCRUM-42: Negative balance limit (applied to transfers)
 */
class TransferServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final int DEBT_LIMIT = 50;
    private static final String ANA = "ana";
    private static final String BOB = "bob";
    private static final String OUTSIDER = "outsider";
    private static final Long ANA_ID = 10L;
    private static final Long BOB_ID = 11L;

    private GroupServiceImpl groupService;
    private GroupMemberRepository groupMemberRepository;
    private UserRepository userRepository;
    private PointTransferRepository transferRepository;
    private UserServiceImpl userService;
    private PointMovementService pointMovementService;
    private GroupMemberSettlementService settlementService;
    private DebtAlertService debtAlertService;

    private TransferServiceImpl transferService;

    private Group group;
    private User ana;
    private User bob;
    private GroupMember anaMember;
    private GroupMember bobMember;

    @BeforeEach
    void setup() throws Exception {
        groupService = mock();
        groupMemberRepository = mock();
        userRepository = mock();
        transferRepository = mock();
        userService = mock();
        pointMovementService = mock();
        settlementService = mock();
        debtAlertService = mock();

        transferService = new TransferServiceImpl(
                groupService,
                groupMemberRepository,
                userRepository,
                transferRepository,
                userService,
                pointMovementService,
                settlementService,
                debtAlertService);

        ana = new User(ANA, "Ana", "ana@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(ana, "id", ANA_ID);
        bob = new User(BOB, "Bob", "bob@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(bob, "id", BOB_ID);

        group = new Group("Family", ana);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        group.changeDebtLimit(DEBT_LIMIT);

        stubGroupWithMembers();
    }

    /**
     * Ana and Bob are both members of the group;
     */
    private void stubGroupWithMembers() throws Exception {
        anaMember = new GroupMember(group, ana, GroupRole.ADMIN);
        bobMember = new GroupMember(group, bob, GroupRole.MEMBER);
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, ANA_ID)).thenReturn(anaMember);
        when(groupService.requireMember(GROUP_ID, BOB_ID)).thenReturn(bobMember);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, ANA_ID))
                .thenReturn(Optional.of(anaMember));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, BOB_ID))
                .thenReturn(Optional.of(bobMember));
        when(settlementService.calculateCurrentPoints(any(GroupMember.class))).thenReturn(0.0);
        when(groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(GROUP_ID, ANA_ID))
                .thenReturn(true);
        when(groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(GROUP_ID, BOB_ID))
                .thenReturn(true);
        when(userService.findByUsername(ANA)).thenReturn(Optional.of(ana));
        when(userService.findByUsername(BOB)).thenReturn(Optional.of(bob));
        when(userRepository.findByUsername(ANA)).thenReturn(Optional.of(ana));
        when(userRepository.findByUsername(BOB)).thenReturn(Optional.of(bob));
        when(transferRepository.save(any(PointTransfer.class))).thenAnswer(call -> call.getArgument(0));
    }

    /* ====== SUCCESSFUL TRANSFERS - SCRUM-98 ====== */

    @Test
    void transferMovesPointsFromSenderToReceiver() throws Exception {
        ana.credit(30);

        transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(BOB, 10));

        assertEquals(20, ana.getBalance());
        assertEquals(10, bob.getBalance());
        verify(debtAlertService).evaluate(anaMember);
        verify(debtAlertService).evaluate(bobMember);
    }

    @Test
    void transferIsRecordedInHistory() throws Exception {
        ana.credit(30);

        TransferDTO result = transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(BOB, 10));

        ArgumentCaptor<PointTransfer> saved = ArgumentCaptor.forClass(PointTransfer.class);
        verify(transferRepository).save(saved.capture());
        assertEquals(group, saved.getValue().getGroup());
        assertEquals(ANA, saved.getValue().getFromUsername());
        assertEquals(BOB, saved.getValue().getToUsername());
        assertEquals(10, saved.getValue().getAmount());

        assertEquals(GROUP_ID, result.groupId());
        assertEquals(10, result.amount());
    }

    /* ====== DEBT LIMIT - SCRUM-98 / SCRUM-42 ====== */

    @Test
    void transferWithinGroupDebtLimitLeavesSenderNegative() throws Exception {
        transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(BOB, 30));

        assertEquals(-30, ana.getBalance());
        assertEquals(30, bob.getBalance());
    }

    @Test
    void transferBeyondGroupDebtLimitIsRejectedAndNothingChanges() {
        assertThrows(
                DebtLimitExceededException.class,
                () -> transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(BOB, 60)));

        assertEquals(0, ana.getBalance());
        assertEquals(0, bob.getBalance());
        verify(transferRepository, never()).save(any(PointTransfer.class));
        verifyNoInteractions(debtAlertService);
    }

    @Test
    void memberAtDebtLimitCanReceivePointsAndSpendAgain() throws Exception {
        ana.debit(50, DEBT_LIMIT);
        bob.credit(20);

        transferService.transfer(GROUP_ID, BOB, new TransferCreateDTO(ANA, 20));
        assertEquals(-30, ana.getBalance());

        transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(BOB, 20));
        assertEquals(-50, ana.getBalance());
    }

    /* ====== INVALID TRANSFERS ====== */

    @Test
    void selfTransferIsRejected() {
        assertThrows(
                SelfTransferException.class,
                () -> transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(ANA, 10)));

        verify(transferRepository, never()).save(any(PointTransfer.class));
    }

    @Test
    void transferToNonMemberFailsWithNotFound() {
        User outsider = new User(OUTSIDER, "Outsider", "o@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(outsider, "id", 99L);
        when(userService.findByUsername(OUTSIDER)).thenReturn(Optional.of(outsider));
        when(groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(GROUP_ID, 99L))
                .thenReturn(false);

        assertThrows(
                MemberNotFoundException.class,
                () -> transferService.transfer(GROUP_ID, ANA, new TransferCreateDTO(OUTSIDER, 10)));

        assertEquals(0, ana.getBalance());
    }

    @Test
    void nonMemberCannotTransfer() throws Exception {
        User outsider = new User(OUTSIDER, "Outsider", "o@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(outsider, "id", 99L);
        when(userService.findByUsername(OUTSIDER)).thenReturn(Optional.of(outsider));
        when(groupService.requireMember(GROUP_ID, 99L))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> transferService.transfer(GROUP_ID, OUTSIDER, new TransferCreateDTO(BOB, 10)));

        assertEquals(0, bob.getBalance());
    }

    @Test
    void transferInMissingGroupFailsWithNotFound() throws Exception {
        when(userService.findByUsername(ANA)).thenReturn(Optional.of(ana));
        when(groupService.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(
                GroupNotFoundException.class,
                () -> transferService.transfer(MISSING_GROUP_ID, ANA, new TransferCreateDTO(BOB, 10)));
    }

    /* ====== HISTORY ====== */

    @Test
    void getTransfersReturnsGroupHistory() throws Exception {
        when(userService.findByUsername(BOB)).thenReturn(Optional.of(bob));
        PointTransfer transfer = new PointTransfer(group, ANA, BOB, 10);
        when(transferRepository.findByGroupId(GROUP_ID)).thenReturn(List.of(transfer));
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, BOB_ID)).thenReturn(new GroupMember(group, bob, GroupRole.MEMBER));

        List<TransferDTO> history = transferService.getTransfers(GROUP_ID, BOB);

        assertEquals(1, history.size());
        assertEquals(ANA, history.get(0).fromUsername());
        assertEquals(BOB, history.get(0).toUsername());
        assertEquals(10, history.get(0).amount());
    }

    @Test
    void nonMemberCannotSeeTransferHistory() throws Exception {
        User outsider = new User(OUTSIDER, "Outsider", "o@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(outsider, "id", 99L);
        when(userService.findByUsername(OUTSIDER)).thenReturn(Optional.of(outsider));
        when(groupService.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupService.requireMember(GROUP_ID, 99L))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(
                InsufficientGroupPermissionsException.class, () -> transferService.getTransfers(GROUP_ID, OUTSIDER));
    }

    @Test
    void getTransfersOfMissingGroupFailsWithNotFound() throws Exception {
        when(userService.findByUsername(ANA)).thenReturn(Optional.of(ana));
        when(groupService.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> transferService.getTransfers(MISSING_GROUP_ID, ANA));
    }
}
