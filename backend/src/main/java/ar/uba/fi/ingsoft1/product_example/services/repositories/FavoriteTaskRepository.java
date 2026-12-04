package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.favorite.FavoriteTask;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteTaskRepository extends JpaRepository<FavoriteTask, Long> {

    List<FavoriteTask> findByMemberId(Long memberId);

    Optional<FavoriteTask> findByMemberIdAndTaskId(Long memberId, Long taskId);

    boolean existsByMemberIdAndTaskId(Long memberId, Long taskId);
}
