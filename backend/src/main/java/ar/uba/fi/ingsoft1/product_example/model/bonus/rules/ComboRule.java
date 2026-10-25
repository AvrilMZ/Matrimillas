package ar.uba.fi.ingsoft1.product_example.model.bonus.rules;

import ar.uba.fi.ingsoft1.product_example.model.bonus.BonusAction;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "group_combo_rules",
        check = @CheckConstraint(name = "check_tasks_completed_at_least_one", constraint = "tasks_completed >= 1"))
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

    @ManyToOne(fetch = FetchType.LAZY, optional = false, cascade = CascadeType.ALL)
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
    @Column(nullable = false)
    private Periodicity resetPeriodicity;

    @Setter
    @Column(nullable = false)
    private long tasksCompleted;

    public ComboRule(
            Group group,
            String name,
            GroupCategory groupCategory,
            BonusAction action,
            Double value,
            Periodicity resetPeriodicity,
            long tasksCompleted) {
        super(group, name, action, value);

        this.groupId = group.getId();
        setCategory(groupCategory);
        this.resetPeriodicity = resetPeriodicity;
        this.tasksCompleted = tasksCompleted;
    }

    @Override
    public String getRuleName() {
        return RULE_NAME;
    }

    @Override
    public boolean meetsConditionForBonus(TaskSubmission submission) {
        return false;
    }

    public void setCategory(GroupCategory groupCategory) {
        if (!groupCategory.getGroup().equals(super.getGroup())) {
            throw new IllegalArgumentException("GroupCategory must belong to the same group as the Task");
        }
        this.groupCategory = groupCategory;
        this.categoryName = groupCategory.getName();
    }
}
