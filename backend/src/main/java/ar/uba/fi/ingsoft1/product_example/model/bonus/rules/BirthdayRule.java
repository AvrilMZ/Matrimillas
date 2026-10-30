package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "group_birthday_rules")
@PrimaryKeyJoinColumn(name = "rule_id")
@NoArgsConstructor
@Getter
public non-sealed class BirthdayRule extends BonusRule {
    public static final String RULE_NAME = "birthday";

    public BirthdayRule(Group group, String name, BonusAction action, Double value) {
        super(group, name, action, value);
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean appliesToTask(Task task) {
        // La regla todavía no puede otorgar puntos, así que no debe destacar tareas.
        return false;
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
