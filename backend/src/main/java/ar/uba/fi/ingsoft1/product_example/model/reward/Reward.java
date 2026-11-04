package ar.uba.fi.ingsoft1.product_example.model.reward;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "group_rewards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Reward {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private Integer cost;

    public Reward(Group group, String name, Integer cost) {
        this.group = group;
        this.name = name;
        this.cost = cost;
    }
}
