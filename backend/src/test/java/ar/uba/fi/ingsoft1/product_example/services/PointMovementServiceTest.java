package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests SCRUM-XXX: Point movement history
 * PointMovementService is tested with mocked repositories.
 */
class PointMovementServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final String USERNAME = "ana";
    private static final Long USER_ID = 10L;
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);

    private PointMovementRepository pointMovementRepository;
    private GroupMemberRepository groupMemberRepository;
    private PointMovementService pointMovementService;

    private GroupMember member;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock(PointMovementRepository.class);
        groupMemberRepository = mock(GroupMemberRepository.class);
        pointMovementService = new PointMovementServiceImpl(pointMovementRepository, groupMemberRepository);

        User user = new User(USERNAME, "Ana", "ana@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", USER_ID);
        Group group = new Group("Family", user);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = new GroupMember(group, user, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", 100L);
    }

    @Test
    void getMovementsReturnsUserMovementsOrderedByCreatedAtDesc() {
        PointMovement older = new PointMovement(member, PointMovementType.TRANSFER, "r", "d", 5.0);
        older.setId(1L);
        older.setCreatedAt(NOW.minusDays(2));
        PointMovement newer = new PointMovement(member, PointMovementType.TASK, "r2", "d2", -3.0);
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
            return true;
        }));
    }

    @Test
    void recordMovementFailsWhenMemberMissing() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, USERNAME))
                .thenReturn(Optional.empty());

        assertThrows(
                NoSuchElementException.class,
                () -> pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.TASK, "r", "d", 5.0));
    }
}
