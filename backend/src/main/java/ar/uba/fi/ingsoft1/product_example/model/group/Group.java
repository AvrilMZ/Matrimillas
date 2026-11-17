package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.bonus.rules.BonusRule;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "groups")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Group {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "creator_id", nullable = false)
    private User creator;

    @Column(name = "debt_limit", nullable = false)
    private int debtLimit = 0;

    /** Number of days earned points remain valid. {@code null} means the application's default validity ({@code app.points.validity}) applies. */
    @Column(name = "points_validity_days")
    private Integer pointsValidityDays;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupStatus status = GroupStatus.ACTIVE;

    @Column(name = "dissolved_at")
    private Instant dissolvedAt;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<GroupCategory> categories = new ArrayList<>();

    public List<GroupCategory> getCategories() {
        return Collections.unmodifiableList(categories);
    }

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<Task> tasks = new ArrayList<>();

    public List<Task> getTasks() {
        return Collections.unmodifiableList(tasks);
    }

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<GroupMember> members = new ArrayList<>();

    public List<GroupMember> getMembers() {
        return Collections.unmodifiableList(members);
    }

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<BonusRule> bonusRules = new ArrayList<>();

    public List<BonusRule> getBonusRules() {
        return Collections.unmodifiableList(bonusRules);
    }

    public Group(String name, User creator) {
        this.name = name;
        this.creator = creator;
    }

    public boolean isDissolved() {
        return status == GroupStatus.DISSOLVED;
    }

    public void dissolve(Instant dissolvedAt) {
        if (isDissolved()) {
            return;
        }
        this.status = GroupStatus.DISSOLVED;
        this.dissolvedAt = dissolvedAt;
    }

    public void changeDebtLimit(int debtLimit) {
        this.debtLimit = debtLimit;
    }

    public void changePointsValidity(Integer days) {
        if (days != null && days < 1) {
            throw new IllegalArgumentException("Points validity must be at least 1 day");
        }
        this.pointsValidityDays = days;
    }

    public GroupCategory addCategory(String categoryName) {
        var category = new GroupCategory(this, categoryName);
        categories.add(category);
        return category;
    }

    public void removeCategory(GroupCategory category) {
        categories.remove(category);
    }

    public GroupMember addMember(User user, GroupRole role) {
        var member = new GroupMember(this, user, role);
        members.add(member);
        return member;
    }

    public BonusRule addRule(BonusRule rule) {
        bonusRules.add(rule);
        return rule;
    }
}
