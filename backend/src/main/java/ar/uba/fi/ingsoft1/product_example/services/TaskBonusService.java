package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.schemas.task.TaskBonusPreviewDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.BonusRuleRepository;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class TaskBonusService {

    private final BonusRuleRepository bonusRuleRepository;

    public List<BonusRule> getActiveRulesForGroup(Long groupId) {
        return bonusRuleRepository.findAllByGroupIdAndActiveTrue(groupId);
    }

    public TaskBonusPreviewDTO buildPreview(
            Task task, GroupMember requester, List<BonusRule> activeBonusRules, Instant now) {
        List<BonusRule> taskBonusRules = activeBonusRules.stream()
                .filter(rule -> rule.appliesToTask(task))
                .toList();
        List<BonusRule> appliedRules = taskBonusRules.stream()
                .filter(rule -> rule.wouldApplyTo(requester, task, now))
                .toList();

        double finalValue = task.getValuation();
        for (BonusRule rule : appliedRules) {
            finalValue = rule.getAction().apply(finalValue, rule.getValue());
        }

        return new TaskBonusPreviewDTO(
                task.getValuation(),
                finalValue,
                !taskBonusRules.isEmpty(),
                appliedRules.stream().map(BonusRule::getName).toList());
    }

    public double applyBonuses(List<BonusRule> bonusRules, TaskSubmission submission, double basePoints) {
        for (BonusRule bonusRule : bonusRules) {
            if (Boolean.TRUE.equals(bonusRule.getActive()) && bonusRule.meetsConditionForBonus(submission))
                basePoints = bonusRule.getAction().apply(basePoints, bonusRule.getValue());
        }
        return basePoints;
    }
}
