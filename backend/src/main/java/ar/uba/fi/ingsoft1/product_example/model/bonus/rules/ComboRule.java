package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.common.time.ArgentinaTime;
import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import jakarta.persistence.*;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "group_combo_rules",
        check = @CheckConstraint(name = "check_required_tasks_at_least_two", constraint = "required_tasks >= 2"))
@PrimaryKeyJoinColumn(name = "rule_id")
@NoArgsConstructor
@Getter
public non-sealed class ComboRule extends BonusRule {
    public static final String RULE_NAME = "combo";

    @Column(nullable = false, name = "category")
    @Getter(AccessLevel.NONE)
    private String categoryName;

    @Column(name = "group_id", nullable = false, updatable = false)
    @Getter(AccessLevel.NONE)
    private Long groupId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns(
            value = {
                @JoinColumn(
                        name = "group_id",
                        referencedColumnName = "group_id",
                        insertable = false,
                        updatable = false,
                        nullable = false),
                @JoinColumn(
                        name = "category",
                        referencedColumnName = "name",
                        insertable = false,
                        updatable = false,
                        nullable = false)
            },
            foreignKey = @ForeignKey(name = "fk_combo_group_category"))
    private GroupCategory groupCategory;

    @Setter
    @Column(nullable = false, name = "required_tasks")
    private long requiredTasks;

    public ComboRule(
            Group group,
            String name,
            GroupCategory groupCategory,
            BonusAction action,
            Double value,
            long requiredTasks) {
        super(group, name, action, value);

        this.groupId = group.getId();
        setCategory(groupCategory);
        this.requiredTasks = requiredTasks;
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean appliesToTask(Task task) {
        return task.getGroupCategory().equals(this.groupCategory);
    }

    @Override
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        if (!appliesToTask(submission.getTask())) {
            return false;
        }

        var completedTasksCount =
                countApprovedSubmissionsInWeek(submission.getSubmitter(), submission.getEffectiveCreatedAt());
        return completedTasksCount == requiredTasks;
    }

    @Override
    public boolean wouldApplyTo(GroupMember submitter, Task task, Instant moment) {
        if (!appliesToTask(task)) {
            return false;
        }

        // The preview simulates the submission that would be created today, so it counts as
        // one more approved activity once the approval flow finishes.
        var completedTasksCount = countApprovedSubmissionsInWeek(submitter, moment);
        return completedTasksCount + 1 == requiredTasks;
    }

    private long countApprovedSubmissionsInWeek(GroupMember submitter, Instant moment) {
        var currentWeekStart = ArgentinaTime.toLocalDate(moment)
                .with(DayOfWeek.MONDAY)
                .atStartOfDay(ArgentinaTime.ZONE)
                .toInstant();
        var currentWeekEnd = currentWeekStart.plus(7, ChronoUnit.DAYS);

        return submitter.getSubmissions().stream()
                .filter(s -> s.getTask().getGroupCategory().equals(this.groupCategory))
                .filter(s -> !s.getEffectiveCreatedAt().isBefore(currentWeekStart)
                        && s.getEffectiveCreatedAt().isBefore(currentWeekEnd))
                .filter(s -> s.getStatus() == TaskSubmissionStatus.APPROVED)
                .count();
    }

    public void setCategory(GroupCategory groupCategory) {
        if (!groupCategory.getGroup().equals(super.getGroup())) {
            throw new IllegalArgumentException("GroupCategory must belong to the same group as the Task");
        }
        this.groupCategory = groupCategory;
        this.categoryName = groupCategory.getName();
    }

    @Override
    public <R> R accept(Visitor<R> visitor) {
        return visitor.visit(this);
    }
}
