package ar.uba.fi.ingsoft1.product_example.model.bonusrule;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import jakarta.persistence.*;
import java.time.LocalDate;
import lombok.*;

@Entity
@Table(name = "group_bonus_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BonusRule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BonusAction action;

    @Column(nullable = false)
    private Integer factor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BonusConditionType conditionType;

    private LocalDate startDate;

    private LocalDate endDate;

    @Builder.Default
    @Column(nullable = false)
    private Boolean active = true;
}
