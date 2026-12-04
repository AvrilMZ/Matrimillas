package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskStatus;
import ar.uba.fi.ingsoft1.product_example.model.task.valuation.TaskValuation;
import ar.uba.fi.ingsoft1.product_example.schemas.task.HistoricalTaskValuationDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.HistoricalTaskValuationRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.TaskValuationRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TaskValuationService {

    private final TaskRepository taskRepository;
    private final TaskValuationRepository taskValuationRepository;
    private final HistoricalTaskValuationRepository historicalTaskValuationRepository;
    private final GroupService groupService;

    @Transactional(readOnly = true)
    public List<HistoricalTaskValuationDTO> getHistoricalTaskValuationsWithUser(Long taskId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        Task task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        Long groupId = task.getGroup().getId();
        groupService.requireMember(groupId, userId);
        return historicalTaskValuationRepository.findByTask(task).stream()
                .map(HistoricalTaskValuationDTO::new)
                .toList();
    }

    @Transactional
    public void createOrUpdateTaskValuation(Long taskId, long value, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        var task = taskRepository.findById(taskId).orElseThrow(() -> new NoSuchEntityException(taskId));
        var groupMember = groupService.requireMember(task.getGroup().getId(), userId);

        if (task.getStatus() != TaskStatus.ACTIVE)
            throw new ConflictException("Task valuation can only be created or updated for active tasks.");

        boolean isLastFiveMinutes = Instant.now().atZone(ArgentinaTime.ZONE).getMinute() >= 55;

        if (isLastFiveMinutes)
            throw new ConflictException(
                    "Task valuation cannot be created or updated in the last 5 minutes of the hour.");

        var taskValuation = task.setValuation(groupMember, value);
        taskValuationRepository.save(taskValuation);
    }

    // TODO change to every hour
    @Scheduled(cron = "50 * * * * *", zone = "America/Argentina/Buenos_Aires")
    @Transactional
    public void saveTaskValuationsAtClose() {
        var activeTasks = taskRepository.findAll().stream()
                .filter(task -> task.getStatus() == TaskStatus.ACTIVE)
                .toList();

        for (var task : activeTasks) {
            var currentValuation = task.getValuations().stream()
                    .mapToLong(TaskValuation::getScore)
                    .average()
                    .orElse(task.getValuation());

            historicalTaskValuationRepository.save(task.addHistoricalValuation(Instant.now(), currentValuation));
        }
    }
}
