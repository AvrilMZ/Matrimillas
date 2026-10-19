package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.task.valuation.TaskValuation;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskValuationRepository extends JpaRepository<TaskValuation, Long> {
    Optional<TaskValuation> findByTaskIdAndMemberId(Long taskId, Long memberId);
}
