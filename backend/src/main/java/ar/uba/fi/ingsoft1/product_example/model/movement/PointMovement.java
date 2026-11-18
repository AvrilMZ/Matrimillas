package ar.uba.fi.ingsoft1.product_example.model.movement;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import jakarta.persistence.*;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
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

    @Column(name = "expiration_notice_sent_at")
    private LocalDateTime expirationNoticeSentAt;

    public PointMovement(
            GroupMember member,
            PointMovementType type,
            String reason,
            String description,
            double amount,
            LocalDateTime obtainedAt,
            Duration validity) {
        this.member = member;
        this.type = type;
        this.reason = reason;
        this.description = description;
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
        this.obtainedAt = obtainedAt;
        this.expiresAt = amount > 0
                ? obtainedAt.plus(Objects.requireNonNull(validity, "A validity is required for positive movements"))
                : null;
        this.remainingAmount = Math.max(amount, 0);
    }
}
