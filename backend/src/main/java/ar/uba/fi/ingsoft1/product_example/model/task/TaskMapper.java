package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;

public class TaskMapper {
    public static TaskDTO mapToDTO(Task task) {
        return new TaskDTO(
                task.getId(),
                task.getStatus(),
                task.getTitle(),
                task.getMaxMembersPerSubmission(),
                task.getMaxParticipants(),
                task.getDueDate(),
                task.getApprovalMethod(),
                task.getPriority(),
                task.getEvidenceType().orElse(null),
                task.getGroupCategory().getName(),
                task.getCreator().getUser().getUsername(),
                task.getAverageValuation());
    }
}
