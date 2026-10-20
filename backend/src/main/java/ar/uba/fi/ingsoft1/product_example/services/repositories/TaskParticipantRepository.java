package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TaskParticipantRepository extends JpaRepository<TaskParticipant, Long> {
    Optional<TaskParticipant> findFirstByParticipantAndTask_GroupCategoryOrderByAssignedAtDesc(
            GroupMember participant, GroupCategory category);
}
