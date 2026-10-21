package ar.uba.fi.ingsoft1.product_example.model.task.valuation;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@NoArgsConstructor
@Table(
        name = "task_valuation",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_task_valuation_natural_key",
                        columnNames = {"task_id", "member_id"}))
@Getter
public class TaskValuation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumns({
        @JoinColumn(name = "member_id", referencedColumnName = "user_id"),
        @JoinColumn(name = "member_group_id", referencedColumnName = "group_id")
    })
    private GroupMember member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", referencedColumnName = "id")
    private Task task;

    @Column(nullable = false)
    @Setter
    private Long score;

    public TaskValuation(GroupMember member, Task task, Long score) {
        this.member = member;
        this.task = task;
        this.score = score;
    }
}
