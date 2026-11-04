package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RewardRepository extends JpaRepository<Reward, Long> {
    List<Reward> findAllByGroupIdOrderByCostAscNameAsc(Long groupId);

    Optional<Reward> findByIdAndGroupId(Long rewardId, Long groupId);

    boolean existsByGroupIdAndNameIgnoringCase(Long groupId, String name);
}
