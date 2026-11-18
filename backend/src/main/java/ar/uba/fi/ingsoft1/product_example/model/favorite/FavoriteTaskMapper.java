package ar.uba.fi.ingsoft1.product_example.model.favorite;

import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.schemas.favorite.FavoriteTaskDTO;

public class FavoriteTaskMapper {

    public static FavoriteTaskDTO toDTO(FavoriteTask favorite) {
        Task task = favorite.getTask();
        return new FavoriteTaskDTO(
                task.getId(),
                task.getTitle(),
                task.getGroupCategory().getName(),
                task.getMaxMembersPerSubmission(),
                task.getMaxParticipants(),
                task.getApprovalMethod(),
                task.getPriority(),
                task.getEvidenceTypes().stream().sorted().toList(),
                task.isEvidenceRequired(),
                task.getValuation());
    }
}
