package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * GlobalStatisticsServiceTest
 * SCRUM-135: Estadisticas globales
 * SCRUM-156: Flujos de puntos
 */
@ExtendWith(MockitoExtension.class)
class GlobalStatisticsServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @Mock
    private PointMovementRepository pointMovementRepository;

    @InjectMocks
    private GlobalStatisticsServiceImpl globalStatisticsService;

    @Test
    void returnsOnlyAggregatedPlatformStatistics() {
        when(userRepository.countByDeletedAtIsNull()).thenReturn(12L);
        when(userRepository.countByStatusAndDeletedAtIsNull(UserStatus.SUSPENDED))
                .thenReturn(2L);
        when(groupMemberRepository.countDistinctGroupsWithActiveMembers()).thenReturn(5L);
        when(groupRepository.countByStatus(GroupStatus.DISSOLVED)).thenReturn(1L);
        when(groupMemberRepository.sumBalances()).thenReturn(145.5);
        when(pointMovementRepository.sumPositiveAmount()).thenReturn(300.0);
        when(pointMovementRepository.sumNegativeAmount()).thenReturn(120.0);

        assertEquals(
                new GlobalStatisticsDTO(12, 2, 5, 1, 145.5, 300.0, 120.0, 180.0),
                globalStatisticsService.getGlobalStatistics());

        verify(userRepository).countByDeletedAtIsNull();
        verify(userRepository).countByStatusAndDeletedAtIsNull(UserStatus.SUSPENDED);
        verify(groupMemberRepository).countDistinctGroupsWithActiveMembers();
        verify(groupRepository).countByStatus(GroupStatus.DISSOLVED);
        verify(groupMemberRepository).sumBalances();
        verify(pointMovementRepository).sumPositiveAmount();
        verify(pointMovementRepository).sumNegativeAmount();
    }
}
