package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {
    List<TaskSubmission> findByTaskId(Long taskId);

    List<TaskSubmission> findByTaskIdAndSubmitter_UserId(Long taskId, Long submitterId);
}
