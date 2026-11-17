package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.ApprovalMethod;
import ar.uba.fi.ingsoft1.product_example.model.task.EvidenceType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskPriority;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskRepository extends JpaRepository<Task, Long> {

    Optional<Task> findById(@NonNull Long id);

    @Query("""
            select task
            from Task task
            where task.id = :id
            """)
    Optional<Task> findByIdForUpdate(@Param("id") Long id);

    List<Task> findAllByGroupAndDeletedAtIsNull(Group group);

    @Query(
            """
            select task
            from Task task
            where task.group.id = :groupId
              and task.deletedAt is null
              and (:title is null or lower(task.title) like lower(concat('%', :title, '%')))
              and (:categoryName is null or lower(task.groupCategory.name) = lower(:categoryName))
              and (:creatorMemberId is null or task.creator.id = :creatorMemberId)
              and (:priority is null or task.priority = :priority)
              and (:approvalMethod is null or task.approvalMethod = :approvalMethod)
              and (:evidenceType is null or :evidenceType member of task.evidenceTypes)
              and (:dueDateFrom is null or task.dueDate >= :dueDateFrom)
              and (:dueDateTo is null or task.dueDate <= :dueDateTo)
            """)
    Page<Task> findTasksForGroup(
            @Param("groupId") Long groupId,
            @Param("title") String title,
            @Param("categoryName") String categoryName,
            @Param("creatorMemberId") Long creatorMemberId,
            @Param("priority") TaskPriority priority,
            @Param("approvalMethod") ApprovalMethod approvalMethod,
            @Param("evidenceType") EvidenceType evidenceType,
            @Param("dueDateFrom") Date dueDateFrom,
            @Param("dueDateTo") Date dueDateTo,
            Pageable pageable);

    List<Task> findAllByGroupId(Long groupId);

    List<Task> findAllByGroupIdAndCategoryName(Long groupId, String categoryName);
}
