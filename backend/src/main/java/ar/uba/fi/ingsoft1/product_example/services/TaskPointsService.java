package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskParticipant;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import java.time.Duration;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskPointsService {

    private final TaskRepository taskRepository;
    private final TaskBonusService taskBonusService;
    private final PointsValidityPolicy pointsValidityPolicy;
    private final DebtAlertService debtAlertService;

    @Value("${app.points.validity:PT720H}")
    private Duration pointsValidity;

    @Transactional
    public void distributePointsIfApproved(TaskSubmission submission) throws ConflictException {
        Task task = submission.getTask();
        if (submission.getStatus() != TaskSubmissionStatus.APPROVED || task.isPointsDistributed()) {
            return;
        }

        if (task.getParticipantAssignments().isEmpty()) {
            throw new ConflictException("Cannot distribute points because the activity has no participants.");
        }

        double totalPoints = task.getValuation();
        double pointsPerParticipant =
                totalPoints / task.getParticipantAssignments().size();
        List<BonusRule> activeBonusRules =
                taskBonusService.getActiveRulesForGroup(task.getGroup().getId());
        Duration pointsValidity = pointsValidityPolicy.validityFor(task.getGroup());
        for (TaskParticipant participant : task.getParticipantAssignments()) {
            var finalPointsAwarded = taskBonusService.applyBonuses(activeBonusRules, submission, pointsPerParticipant);
            participant.setPointsAwarded(finalPointsAwarded);
            participant.getParticipant().getUser().credit(finalPointsAwarded);
            participant
                    .getParticipant()
                    .addPointMovement(
                            PointMovementType.TASK,
                            "Task approved: " + task.getTitle(),
                            "Task \"" + task.getTitle() + "\" was approved and you earned " + finalPointsAwarded
                                    + " points.",
                            finalPointsAwarded,
                            pointsValidity);
            debtAlertService.evaluate(participant.getParticipant());
        }

        task.markPointsDistributed();
        taskRepository.save(task);
    }
}
