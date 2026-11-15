package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskBonusPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskParticipantDTO;

public class TaskMapper {
    public static TaskDTO mapToDTO(Task task, TaskBonusPreviewDTO bonusPreview) {
        return new TaskDTO(
                task.getId(),
                task.getStatus(),
                task.getTitle(),
                task.getMaxMembersPerSubmission(),
                task.getMaxParticipants(),
                task.getParticipantAssignments().stream()
                        .map(TaskParticipantDTO::new)
                        .toList(),
                task.getCreator().getUser().getUsername(),
                ArgentinaTime.toLocalDate(task.getDueDate().toInstant()),
                task.getApprovalMethod(),
                task.getPriority(),
                task.getEvidenceTypes().stream().sorted().toList(),
                task.isEvidenceRequired(),
                task.getGroupCategory().getName(),
                task.getCreator().getUser().getUsername(),
                task.getValuation(),
                bonusPreview);
    }
}
