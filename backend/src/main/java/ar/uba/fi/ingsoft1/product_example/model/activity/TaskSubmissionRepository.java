package ar.uba.fi.ingsoft1.product_example.model.activity;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {
    List<TaskSubmission> findByActivityId(Long activityId);
}
