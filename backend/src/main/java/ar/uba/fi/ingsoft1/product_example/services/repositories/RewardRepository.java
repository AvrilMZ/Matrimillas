package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RewardRepository extends JpaRepository<Reward, Long> {
    List<Reward> findByGroupId(Long groupId);

    boolean existsByGroupIdAndNameIgnoringCase(Long groupId, String name);
}
