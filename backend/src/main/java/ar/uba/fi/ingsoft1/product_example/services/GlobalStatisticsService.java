package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.user.UserStatus;
import ar.uba.fi.ingsoft1.product_example.schemas.user.GlobalStatisticsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GlobalStatisticsService {
    private final UserRepository userRepository;
    private final GroupMemberRepository groupMemberRepository;

    @Transactional(readOnly = true)
    public GlobalStatisticsDTO getGlobalStatistics() {
        return new GlobalStatisticsDTO(
                userRepository.count(),
                userRepository.countByStatus(UserStatus.SUSPENDED),
                groupMemberRepository.countDistinctGroupsWithActiveMembers(),
                userRepository.sumBalances());
    }
}
