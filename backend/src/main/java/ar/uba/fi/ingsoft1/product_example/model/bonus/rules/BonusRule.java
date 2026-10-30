package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.*;
import org.hibernate.annotations.ConcreteProxy;

@Entity
@Table(name = "group_bonus_rules")
@Inheritance(strategy = InheritanceType.JOINED)
@ConcreteProxy
@Getter
@NoArgsConstructor
public abstract sealed class BonusRule permits BirthdayRule, ComboRule, DateRule, WeekendRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(nullable = false)
    @Setter
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Setter
    private BonusAction action;

    @Column(name = "bonus_value", nullable = false)
    @Setter
    private Double value;

    @Column(nullable = false)
    @Setter
    private Boolean active = true;

    protected BonusRule(Group group, String name, BonusAction action, Double value) {
        this.group = group;
        this.name = name;
        this.action = action;
        this.value = value;
        group.addRule(this);
    }

    public abstract String getRuleName();

    public abstract boolean meetsConditionForBonus(TaskSubmission submission);

    public boolean appliesToTask(Task task) {
        return true;
    }

    public boolean wouldApplyTo(GroupMember submitter, Task task, Instant moment) {
        return false;
    }

    public interface Visitor<R> {
        R visit(BirthdayRule rule);

        R visit(ComboRule rule);

        R visit(DateRule rule);

        R visit(WeekendRule rule);
    }

    public abstract <R> R accept(Visitor<R> visitor);
}
