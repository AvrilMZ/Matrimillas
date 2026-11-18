package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NonNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long>, JpaSpecificationExecutor<Task> {

    Optional<Task> findById(@NonNull Long id);

    @Query("""
            select task
            from Task task
            where task.id = :id
            """)
    Optional<Task> findByIdForUpdate(@Param("id") Long id);

    List<Task> findAllByGroupAndDeletedAtIsNull(Group group);

    List<Task> findAllByGroupId(Long groupId);

    List<Task> findAllByGroupIdAndCategoryName(Long groupId, String categoryName);
}
