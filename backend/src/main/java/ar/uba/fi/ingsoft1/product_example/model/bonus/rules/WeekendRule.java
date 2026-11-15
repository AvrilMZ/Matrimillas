package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.DayOfWeek;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "group_weekend_rules")
@PrimaryKeyJoinColumn(name = "rule_id")
@NoArgsConstructor
@Getter
public non-sealed class WeekendRule extends BonusRule {
    public static final String RULE_NAME = "weekend";

    public WeekendRule(Group group, String name, BonusAction action, Double value) {
        super(group, name, action, value);
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        return isWeekend(submission.getEffectiveCreatedAt());
    }

    @Override
    public boolean wouldApplyTo(GroupMember submitter, Task task, Instant moment) {
        return isWeekend(moment);
    }

    private boolean isWeekend(Instant moment) {
        DayOfWeek day = ArgentinaTime.toLocalDate(moment).getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    @Override
    public <R> R accept(Visitor<R> visitor) {
        return visitor.visit(this);
    }
}
