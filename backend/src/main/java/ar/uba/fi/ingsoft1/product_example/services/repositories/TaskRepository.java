package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Optional<Task> findById(Long id);

    List<Task> findAllByGroupAndDeletedAtIsNull(Group group);
}
