package ar.uba.fi.ingsoft1.product_example.model.movement;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import jakarta.persistence.*;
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

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(name = "username", nullable = false)
    private String username;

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

    public PointMovement(
            Group group, String username, PointMovementType type, String reason, String description, double amount) {
        this.group = group;
        this.username = username;
        this.type = type;
        this.reason = reason;
        this.description = description;
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
    }
}
