package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "group_date_rules")
@PrimaryKeyJoinColumn(name = "rule_id")
@NoArgsConstructor
@Getter
public non-sealed class DateRule extends BonusRule {
    public static final String RULE_NAME = "date";

    @Setter
    @Column(nullable = false)
    private MonthDay rangeStart;

    @Setter
    @Column(nullable = false)
    private MonthDay rangeEnd;

    public DateRule(
            Group group, String name, BonusAction action, Double value, MonthDay rangeStart, MonthDay rangeEnd) {
        super(group, name, action, value);
        this.rangeStart = rangeStart;
        this.rangeEnd = rangeEnd;
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        return isWithinRange(submission.getEffectiveCreatedAt());
    }

    @Override
    public boolean wouldApplyTo(GroupMember submitter, Task task, Instant moment) {
        return isWithinRange(moment);
    }

    private boolean isWithinRange(Instant moment) {
        LocalDate date = ArgentinaTime.toLocalDate(moment);
        MonthDay monthDay = MonthDay.from(date);
        return !monthDay.isBefore(rangeStart) && !monthDay.isAfter(rangeEnd);
    }

    @Override
    public <R> R accept(Visitor<R> visitor) {
        return visitor.visit(this);
    }
}
