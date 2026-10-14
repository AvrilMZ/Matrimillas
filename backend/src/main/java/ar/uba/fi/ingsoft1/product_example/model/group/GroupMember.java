package ar.uba.fi.ingsoft1.product_example.model.group;

import jakarta.persistence.*;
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
                        columnNames = {"group_id", "username"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(nullable = false)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupRole role;

    public GroupMember(Group group, String username, GroupRole role) {
        this.group = group;
        this.username = username;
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
}
