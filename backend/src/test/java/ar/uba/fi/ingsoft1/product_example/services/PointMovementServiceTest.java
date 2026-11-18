package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit tests for point movement history and automatic point expiration.
 * PointMovementService is tested with mocked repositories.
 */
class PointMovementServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final String USERNAME = "ana";
    private static final Long USER_ID = 10L;
    private static final Long MEMBER_ID = 100L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);
    private static final Duration VALIDITY = Duration.ofDays(30);

    private PointMovementRepository pointMovementRepository;
    private GroupMemberRepository groupMemberRepository;
    private PointMovementService pointMovementService;

    private User user;
    private GroupMember member;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock(PointMovementRepository.class);
        groupMemberRepository = mock(GroupMemberRepository.class);
        pointMovementService = new PointMovementServiceImpl(
                pointMovementRepository, groupMemberRepository, new PointsValidityPolicy(VALIDITY));

        user = new User(USERNAME, "Ana", "ana@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        Group group = new Group("Family", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = new GroupMember(group, user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
    }

    @Test
    void getMovementsReturnsUserMovementsOrderedByCreatedAtDesc() {
        PointMovement older = new PointMovement(member, PointMovementType.TRANSFER, "r", "d", 5.0, NOW, VALIDITY);
        older.setId(1L);
        older.setCreatedAt(NOW.minusDays(2));
        PointMovement newer = new PointMovement(member, PointMovementType.TASK, "r2", "d2", -3.0, NOW, null);
        newer.setId(2L);
        newer.setCreatedAt(NOW);

        when(pointMovementRepository.findByMember_Group_IdAndMember_User_UsernameOrderByCreatedAtDesc(
                        GROUP_ID, USERNAME))
                .thenReturn(List.of(newer, older));

        List<PointMovementDTO> movements = pointMovementService.getMovements(GROUP_ID, USERNAME);

        assertEquals(2, movements.size());
        assertEquals(2L, movements.get(0).id());
        assertEquals(NOW, movements.get(0).createdAt());
        assertEquals(PointMovementType.TASK, movements.get(0).type());
        assertEquals(-3.0, movements.get(0).amount());
        assertEquals(1L, movements.get(1).id());
        assertEquals(NOW.minusDays(2), movements.get(1).createdAt());
        assertEquals(5.0, movements.get(1).amount());
    }

    @Test
    void getMovementsReturnsEmptyWhenNoMovements() {
        when(pointMovementRepository.findByMember_Group_IdAndMember_User_UsernameOrderByCreatedAtDesc(
                        GROUP_ID, USERNAME))
                .thenReturn(List.of());

        List<PointMovementDTO> movements = pointMovementService.getMovements(GROUP_ID, USERNAME);

        assertEquals(0, movements.size());
    }

    @Test
    void recordMovementSavesMovementWithMember() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.of(member));

        pointMovementService.recordMovement(
                GROUP_ID, USERNAME, PointMovementType.BONUS, "Bono", "Bono de cumpleaños", 10.0);

        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(member, m.getMember());
            assertEquals(USERNAME, m.getMember().getUser().getUsername());
            assertEquals(PointMovementType.BONUS, m.getType());
            assertEquals("Bono", m.getReason());
            assertEquals("Bono de cumpleaños", m.getDescription());
            assertEquals(10.0, m.getAmount());
            assertNotNull(m.getObtainedAt());
            assertNotNull(m.getExpiresAt());
            assertEquals(m.getObtainedAt().plus(VALIDITY), m.getExpiresAt());
            assertEquals(10.0, m.getRemainingAmount());
            return true;
        }));
    }

    @Test
    void recordMovementUsesTheGroupPointsValidityWhenConfigured() {
        member.getGroup().changePointsValidity(10);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.of(member));
        when(pointMovementRepository.save(any(PointMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.BONUS, "Bono", "d", 10.0);

        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(m.getObtainedAt().plusDays(10), m.getExpiresAt());
            return true;
        }));
    }

    @Test
    void changingTheGroupPointsValidityDoesNotAlterAlreadyRecordedMovements() {
        member.getGroup().changePointsValidity(10);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.of(member));
        when(pointMovementRepository.save(any(PointMovement.class))).thenAnswer(inv -> inv.getArgument(0));

        pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.BONUS, "Primero", "d", 10.0);
        member.getGroup().changePointsValidity(3);
        pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.BONUS, "Segundo", "d", 5.0);

        var captor = org.mockito.ArgumentCaptor.forClass(PointMovement.class);
        verify(pointMovementRepository, org.mockito.Mockito.times(2)).save(captor.capture());
        PointMovement first = captor.getAllValues().get(0);
        PointMovement second = captor.getAllValues().get(1);
        assertEquals(first.getObtainedAt().plusDays(10), first.getExpiresAt());
        assertEquals(second.getObtainedAt().plusDays(3), second.getExpiresAt());
    }

    @Test
    void recordMovementConsumesLotsThatExpireFirst() {
        PointMovement earlier = lot(10.0, LocalDateTime.now().plusDays(2));
        PointMovement later = lot(10.0, LocalDateTime.now().plusDays(5));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.of(member));
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of());
        when(pointMovementRepository.findAvailableLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of(earlier, later));
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(20.0);

        pointMovementService.recordMovement(
                GROUP_ID, USERNAME, PointMovementType.REWARD, "Canje", "Canje de recompensa", -15.0);

        assertEquals(0, earlier.getRemainingAmount());
        assertEquals(5.0, later.getRemainingAmount());
        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(PointMovementType.REWARD, m.getType());
            assertEquals(-15.0, m.getAmount());
            assertNull(m.getExpiresAt());
            return true;
        }));
    }

    @Test
    void expirePointsDeductsBalanceAndRecordsExpirationMovement() {
        user.credit(10);
        PointMovement expired = lot(10.0, LocalDateTime.now().minusDays(1));
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of(expired));
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(10.0);

        double expiredPoints = pointMovementService.expirePoints(member);

        assertEquals(10.0, expiredPoints);
        assertEquals(0, expired.getRemainingAmount());
        assertEquals(0, user.getBalance());
        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(PointMovementType.EXPIRATION, m.getType());
            assertEquals("Vencimiento", m.getReason());
            assertEquals(-10.0, m.getAmount());
            return true;
        }));
    }

    @Test
    void expirePointsOnlyDeductsThePartThatStillBacksAPositiveBalance() {
        user.credit(4);
        PointMovement expired = lot(10.0, LocalDateTime.now().minusDays(1));
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of(expired));
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(4.0);

        double expiredPoints = pointMovementService.expirePoints(member);

        assertEquals(4.0, expiredPoints);
        assertEquals(0, expired.getRemainingAmount());
        assertEquals(0, user.getBalance());
        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(-4.0, m.getAmount());
            return true;
        }));
    }

    @Test
    void expirePointsDoesNothingWhenThereAreNoExpiredLots() {
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of());

        assertEquals(0, pointMovementService.expirePoints(member));
        verify(pointMovementRepository, never()).save(any(PointMovement.class));
    }

    @Test
    void expirePointsForAllMembersProcessesEveryActiveMembership() {
        when(groupMemberRepository.findByActiveTrue()).thenReturn(List.of(member));
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of());

        ((PointMovementServiceImpl) pointMovementService).expirePointsForAllMembers();

        verify(pointMovementRepository).findExpiredLotsByMemberId(eq(MEMBER_ID), any());
    }

    @Test
    void getUpcomingExpirationsGroupsPointsByExpirationDate() {
        LocalDateTime firstDate = LocalDateTime.now().plusDays(2);
        LocalDateTime secondDate = LocalDateTime.now().plusDays(5);
        when(pointMovementRepository.findAvailableLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of(lot(10.0, firstDate), lot(5.0, firstDate), lot(7.0, secondDate)));
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(22.0);

        List<PointExpirationDTO> expirations = pointMovementService.getUpcomingExpirations(member);

        assertEquals(2, expirations.size());
        assertEquals(firstDate, expirations.get(0).expiresAt());
        assertEquals(15.0, expirations.get(0).amount());
        assertEquals(secondDate, expirations.get(1).expiresAt());
        assertEquals(7.0, expirations.get(1).amount());
    }

    @Test
    void getUpcomingExpirationsCapsAmountsAtTheCurrentBalance() {
        LocalDateTime firstDate = LocalDateTime.now().plusDays(2);
        when(pointMovementRepository.findAvailableLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of(
                        lot(10.0, firstDate), lot(10.0, LocalDateTime.now().plusDays(5))));
        when(pointMovementRepository.sumAmountByGroupIdAndMemberUserId(GROUP_ID, USER_ID))
                .thenReturn(6.0);

        List<PointExpirationDTO> expirations = pointMovementService.getUpcomingExpirations(member);

        assertEquals(1, expirations.size());
        assertEquals(6.0, expirations.get(0).amount());
    }

    @Test
    void expirePointsFindsMemberByGroupAndUsername() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.of(member));
        when(pointMovementRepository.findExpiredLotsByMemberId(eq(MEMBER_ID), any()))
                .thenReturn(List.of());

        assertEquals(0, pointMovementService.expirePoints(GROUP_ID, USERNAME));
    }

    @Test
    void expirePointsByUsernameFailsWhenMemberMissing() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(NoSuchElementException.class, () -> pointMovementService.expirePoints(GROUP_ID, USERNAME));
    }

    @Test
    void recordMovementFailsWhenMemberMissing() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.TASK, "r", "d", 5.0));
    }

    private PointMovement lot(double amount, LocalDateTime expiresAt) {
        PointMovement lot = new PointMovement(
                member, PointMovementType.TASK, "Task", "Task approved", amount, expiresAt.minusDays(30), VALIDITY);
        lot.setId((long) (Math.random() * 100000));
        return lot;
    }
}
