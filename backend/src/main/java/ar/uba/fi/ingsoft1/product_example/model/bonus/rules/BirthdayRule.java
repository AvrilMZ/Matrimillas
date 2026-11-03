package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "group_birthday_rules")
@PrimaryKeyJoinColumn(name = "rule_id")
@NoArgsConstructor
@Getter
public non-sealed class BirthdayRule extends BonusRule {
    public static final String RULE_NAME = "birthday";

    private static final ZoneId ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");

    public BirthdayRule(Group group, String name, BonusAction action, Double value) {
        super(group, name, action, value);
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        return isBirthdayOf(submission.getSubmitter(), submission.getCreatedAt());
    }

    @Override
    public boolean wouldApplyTo(GroupMember submitter, Task task, Instant moment) {
        return isBirthdayOf(submitter, moment);
    }

    private boolean isBirthdayOf(GroupMember member, Instant moment) {
        LocalDate day = moment.atZone(ARGENTINA).toLocalDate();
        return member.getUser().isBirthdayOn(day);
    }

    @Override
    public <R> R accept(Visitor<R> visitor) {
        return visitor.visit(this);
    }
}
