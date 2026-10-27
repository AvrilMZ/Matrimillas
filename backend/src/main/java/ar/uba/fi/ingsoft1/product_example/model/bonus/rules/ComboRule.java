package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmissionStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.ZoneOffset;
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
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        var submissionDate = submission.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
        var currentWeekStart = submissionDate.with(java.time.DayOfWeek.MONDAY).atStartOfDay(ZoneOffset.UTC);
        var currentWeekEnd = currentWeekStart.plusWeeks(1);

        var completedTasksCount = submission.getSubmitter().getSubmissions().stream()
                .filter(s -> s.getTask().getGroupCategory().equals(this.groupCategory))
                .filter(s -> s.getCreatedAt().isAfter(Instant.from(currentWeekStart))
                        && s.getCreatedAt().isBefore(Instant.from(currentWeekEnd)))
                .filter(s -> s.getStatus() == TaskSubmissionStatus.APPROVED)
                .count();

        return completedTasksCount == requiredTasks;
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
