package ar.uba.fi.ingsoft1.product_example.model.bonusrule;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BonusRuleRepository extends JpaRepository<BonusRule, Long> {

    List<BonusRule> findAllByGroupIdAndActiveTrue(Long groupId);

    Optional<BonusRule> findByIdAndGroupId(Long id, Long groupId);
}
