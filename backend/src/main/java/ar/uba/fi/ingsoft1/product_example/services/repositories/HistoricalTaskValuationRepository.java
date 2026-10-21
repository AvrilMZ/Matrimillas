package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.HistoricalTaskValuation;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HistoricalTaskValuationRepository extends JpaRepository<HistoricalTaskValuation, Long> {
    List<HistoricalTaskValuation> findByTask(Task task);
}
