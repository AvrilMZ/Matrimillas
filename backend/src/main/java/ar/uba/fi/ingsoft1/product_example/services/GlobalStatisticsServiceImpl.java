package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus;
import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.PointMovementRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GlobalStatisticsServiceImpl implements GlobalStatisticsService {
    private final UserRepository userRepository;
    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final PointMovementRepository pointMovementRepository;

    @Override
    @Transactional(readOnly = true)
    public GlobalStatisticsDTO getGlobalStatistics() {
        double positivePointsFlow = pointMovementRepository.sumPositiveAmount();
        double negativePointsFlow = pointMovementRepository.sumNegativeAmount();
        double netPointsFlow = positivePointsFlow - negativePointsFlow;

        return new GlobalStatisticsDTO(
                userRepository.countByDeletedAtIsNull(),
                userRepository.countByStatusAndDeletedAtIsNull(UserStatus.SUSPENDED),
                groupMemberRepository.countDistinctGroupsWithActiveMembers(),
                groupRepository.countByStatus(GroupStatus.DISSOLVED),
                groupMemberRepository.sumBalances(),
                positivePointsFlow,
                negativePointsFlow,
                netPointsFlow);
    }
}
