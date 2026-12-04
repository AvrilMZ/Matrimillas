package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.TaskMapper;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskDTO;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TaskDtoAssembler {

    private final TaskBonusService taskBonusService;

    public TaskDTO toDto(Task task, GroupMember requester) {
        return toDto(
                task,
                requester,
                taskBonusService.getActiveRulesForGroup(task.getGroup().getId()),
                Instant.now());
    }

    public TaskDTO toDto(Task task, GroupMember requester, List<BonusRule> activeBonusRules, Instant now) {
        return TaskMapper.mapToDTO(task, taskBonusService.buildPreview(task, requester, activeBonusRules, now));
    }
}
