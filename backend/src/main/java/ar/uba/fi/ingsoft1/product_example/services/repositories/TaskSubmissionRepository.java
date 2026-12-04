package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskSubmissionRepository extends JpaRepository<TaskSubmission, Long> {
    List<TaskSubmission> findByTaskId(Long taskId);

    boolean existsByAppealOfId(Long appealedSubmissionId);

    List<TaskSubmission> findByTaskIdAndSubmitter_UserId(Long taskId, Long submitterId);

    @Query(
            """
        SELECT COUNT(ts)
        FROM GroupCategory gc JOIN gc.tasks t JOIN t.submissions ts
        WHERE gc.name = :groupCategory
          AND ts.submitter.user.id = :submitterId
          AND ts.createdAt > :after
""")
    long countSubmissionsByCategoryAndSubmitter_UserIdAndCreatedAtAfter(
            @Param("groupCategory") String groupCategory,
            @Param("submitterId") Long submitterId,
            @Param("after") Instant after);
}
