package ar.uba.fi.ingsoft1.product_example.model.group;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "group_member_settlements")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupMemberSettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_member_id", nullable = false)
    private GroupMember member;

    @Column(nullable = false)
    private double pointsDeducted;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private GroupExitReason reason;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    public GroupMemberSettlement(GroupMember member, double pointsDeducted, GroupExitReason reason) {
        this.member = member;
        this.pointsDeducted = pointsDeducted;
        this.reason = reason;
        this.createdAt = LocalDateTime.now();
    }
}
