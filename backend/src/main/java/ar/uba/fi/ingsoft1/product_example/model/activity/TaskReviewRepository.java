package ar.uba.fi.ingsoft1.product_example.model.activity;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskReviewRepository extends JpaRepository<TaskReview, Long> {
    List<TaskReview> findBySubmissionId(Long submissionId);

    boolean existsBySubmissionIdAndReviewerUsername(Long submissionId, String username);
}
