package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.schemas.movement.PointMovementDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import java.time.LocalDateTime;
import java.util.List;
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
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 1, 1, 10, 0);

    private PointMovementRepository pointMovementRepository;
    private GroupRepository groupRepository;
    private PointMovementService pointMovementService;

    private Group group;

    @BeforeEach
    void setup() {
        pointMovementRepository = mock(PointMovementRepository.class);
        groupRepository = mock(GroupRepository.class);
        pointMovementService = new PointMovementServiceImpl(pointMovementRepository, groupRepository);

        group = new Group("Family", null);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    @Test
    void getMovementsReturnsUserMovementsOrderedByCreatedAtDesc() {
        PointMovement older = new PointMovement(group, USERNAME, PointMovementType.TRANSFER, "r", "d", 5.0);
        older.setId(1L);
        older.setCreatedAt(NOW.minusDays(2));
        PointMovement newer = new PointMovement(group, USERNAME, PointMovementType.TASK, "r2", "d2", -3.0);
        newer.setId(2L);
        newer.setCreatedAt(NOW);

        when(pointMovementRepository.findByGroupIdAndUsernameOrderByCreatedAtDesc(GROUP_ID, USERNAME))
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
        when(pointMovementRepository.findByGroupIdAndUsernameOrderByCreatedAtDesc(GROUP_ID, USERNAME))
                .thenReturn(List.of());

        List<PointMovementDTO> movements = pointMovementService.getMovements(GROUP_ID, USERNAME);

        assertEquals(0, movements.size());
    }

    @Test
    void recordMovementSavesMovementWithGroup() throws GroupNotFoundException {
        when(groupRepository.findById(GROUP_ID)).thenReturn(java.util.Optional.of(group));

        pointMovementService.recordMovement(
                GROUP_ID, USERNAME, PointMovementType.BONUS, "Bono", "Bono de cumpleaños", 10.0);

        verify(pointMovementRepository).save(argThat(m -> {
            assertEquals(group, m.getGroup());
            assertEquals(USERNAME, m.getUsername());
            assertEquals(PointMovementType.BONUS, m.getType());
            assertEquals("Bono", m.getReason());
            assertEquals("Bono de cumpleaños", m.getDescription());
            assertEquals(10.0, m.getAmount());
            return true;
        }));
    }

    @Test
    void recordMovementFailsWhenGroupMissing() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(java.util.Optional.empty());

        assertThrows(
                GroupNotFoundException.class,
                () -> pointMovementService.recordMovement(GROUP_ID, USERNAME, PointMovementType.TASK, "r", "d", 5.0));
    }
}
