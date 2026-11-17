package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointBalanceDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointExpirationDTO;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PointBalanceServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long USER_ID = 10L;

    private GroupService groupService;
    private GroupMemberSettlementService settlementService;
    private PointMovementService pointMovementService;
    private PointBalanceService pointBalanceService;

    private GroupMember member;

    @BeforeEach
    void setup() {
        groupService = mock();
        settlementService = mock();
        pointMovementService = mock();
        pointBalanceService = new PointBalanceServiceImpl(groupService, settlementService, pointMovementService);

        User user = new User("ana", "Ana", "ana@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        Group group = new Group("Family", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = new GroupMember(group, user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", 100L);
    }

    @Test
    void getBalanceReturnsUpcomingExpirationsAndSoonPoints() {
        LocalDateTime soon = LocalDateTime.now().plusDays(2);
        LocalDateTime later = LocalDateTime.now().plusDays(10);
        when(pointMovementService.getUpcomingExpirations(member))
                .thenReturn(List.of(new PointExpirationDTO(soon, 10.0), new PointExpirationDTO(later, 5.0)));
        when(settlementService.calculateCurrentPoints(member)).thenReturn(30.0);

        PointBalanceDTO result = pointBalanceService.getBalance(member);

        assertEquals(30.0, result.groupBalance());
        assertEquals(10.0, result.expiringSoonPoints());
        assertEquals(soon, result.nextExpirationDate());
        assertEquals(10.0, result.nextExpirationPoints());
        assertEquals(2, result.upcomingExpirations().size());
    }

    @Test
    void getBalanceWithoutUpcomingExpirationsReturnsZeroAndNullDate() {
        when(pointMovementService.getUpcomingExpirations(member)).thenReturn(List.of());
        when(settlementService.calculateCurrentPoints(member)).thenReturn(0.0);

        PointBalanceDTO result = pointBalanceService.getBalance(member);

        assertEquals(0.0, result.groupBalance());
        assertEquals(0.0, result.expiringSoonPoints());
        assertNull(result.nextExpirationDate());
        assertEquals(0.0, result.nextExpirationPoints());
    }

    @Test
    void getBalanceForGroupRequiresMembership() throws Exception {
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID))
                .thenReturn(Optional.of(new GroupDTO(GROUP_ID, "Family", 0, null)));
        when(groupService.requireMember(GROUP_ID, USER_ID)).thenReturn(member);
        when(pointMovementService.getUpcomingExpirations(member)).thenReturn(List.of());
        when(settlementService.calculateCurrentPoints(member)).thenReturn(12.0);

        PointBalanceDTO result = pointBalanceService.getBalance(GROUP_ID, USER_ID);

        assertEquals(12.0, result.groupBalance());
    }

    @Test
    void getBalanceForMissingGroupThrowsNotFound() throws Exception {
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> pointBalanceService.getBalance(GROUP_ID, USER_ID));
    }

    @Test
    void getBalanceForOutsiderThrowsMissingPermissions() throws Exception {
        when(groupService.getGroupByIdForUser(GROUP_ID, USER_ID))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        assertThrows(MissingPermissionsException.class, () -> pointBalanceService.getBalance(GROUP_ID, USER_ID));
    }
}
