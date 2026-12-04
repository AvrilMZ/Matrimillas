package ar.uba.fi.ingsoft1.product_example.model.transfer;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "point_transfers")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PointTransfer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(name = "from_username", nullable = false)
    private String fromUsername;

    @Column(name = "to_username", nullable = false)
    private String toUsername;

    @Column(nullable = false)
    private int amount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public PointTransfer(Group group, String fromUsername, String toUsername, int amount) {
        this.group = group;
        this.fromUsername = fromUsername;
        this.toUsername = toUsername;
        this.amount = amount;
        this.createdAt = LocalDateTime.now();
    }
}
