package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovement;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import ar.uba.fi.ingsoft1.product_example.model.task.submission.TaskSubmission;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "group_members",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_group_user",
                        columnNames = {"group_id", "user_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupRole role;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "creator", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    @OneToMany(mappedBy = "submitter", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<TaskSubmission> submissions = new ArrayList<>();

    @OneToMany(mappedBy = "member", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @Getter(AccessLevel.NONE)
    private List<PointMovement> pointMovements = new ArrayList<>();

    public List<PointMovement> getPointMovements() {
        return Collections.unmodifiableList(pointMovements);
    }

    public GroupMember(Group group, User user, GroupRole role) {
        this.group = group;
        this.user = user;
        this.role = role;
    }

    public boolean isAdmin() {
        return role == GroupRole.ADMIN;
    }

    public boolean canReview() {
        return role.canReview();
    }

    public boolean canManageGroup() {
        return role.canManageGroup();
    }

    public void changeRole(GroupRole newRole) {
        this.role = newRole;
    }

    public void leave() {
        this.active = false;
    }

    public void reactivate(GroupRole role) {
        this.active = true;
        this.role = role;
    }

    public PointMovement addPointMovement(
            PointMovementType type, String reason, String description, double amount, Duration validity) {
        PointMovement pointMovement =
                new PointMovement(this, type, reason, description, amount, LocalDateTime.now(), validity);
        pointMovements.add(pointMovement);
        return pointMovement;
    }
}
