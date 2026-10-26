package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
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
        return false;
    }

    @Override
    public <R> R accept(Visitor<R> visitor) {
        return visitor.visit(this);
    }
}
