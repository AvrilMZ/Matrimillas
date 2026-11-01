package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * GlobalStatisticsServiceTest
 * SCRUM-135: Estadisticas globales
 */
@ExtendWith(MockitoExtension.class)
class GlobalStatisticsServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @InjectMocks
    private GlobalStatisticsService globalStatisticsService;

    @Test
    void returnsOnlyAggregatedPlatformStatistics() {
        when(userRepository.count()).thenReturn(12L);
        when(userRepository.countByStatus(UserStatus.SUSPENDED)).thenReturn(2L);
        when(groupMemberRepository.countDistinctGroupsWithActiveMembers()).thenReturn(5L);
        when(userRepository.sumBalances()).thenReturn(145.5);

        assertEquals(new GlobalStatisticsDTO(12, 2, 5, 145.5), globalStatisticsService.getGlobalStatistics());

        verify(userRepository).count();
        verify(userRepository).countByStatus(UserStatus.SUSPENDED);
        verify(groupMemberRepository).countDistinctGroupsWithActiveMembers();
        verify(userRepository).sumBalances();
    }
}
