package ar.uba.fi.ingsoft1.product_example.model.movement;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "point_movements")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class PointMovement {

    public static final Duration DEFAULT_VALIDITY = Duration.ofDays(30);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_member_id", nullable = false)
    private GroupMember member;

    @Column(name = "type", nullable = false)
    @Enumerated(EnumType.STRING)
    private PointMovementType type;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "amount", nullable = false)
    private double amount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "obtained_at", nullable = false)
    private LocalDateTime obtainedAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "remaining_amount", nullable = false)
    private double remainingAmount;

    public PointMovement(GroupMember member, PointMovementType type, String reason, String description, double amount) {
        this(member, type, reason, description, amount, LocalDateTime.now(), null);
        if (amount > 0) {
            this.expiresAt = this.obtainedAt.plus(DEFAULT_VALIDITY);
        }
    }

    public PointMovement(
            GroupMember member,
            PointMovementType type,
            String reason,
            String description,
            double amount,
            LocalDateTime obtainedAt,
            LocalDateTime expiresAt) {
        this.member = member;
        this.type = type;
        this.reason = reason;
        this.description = description;
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
        this.obtainedAt = obtainedAt;
        this.expiresAt = expiresAt;
        this.remainingAmount = Math.max(amount, 0);
    }
}
