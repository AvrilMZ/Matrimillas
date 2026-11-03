package ar.uba.fi.ingsoft1.product_example.model.favorite;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

@Getter
@Entity
@Table(
        name = "favorite_tasks",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_favorite_member_task",
                        columnNames = {"member_id", "task_id"}))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class FavoriteTask {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private GroupMember member;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Task task;

    public FavoriteTask(GroupMember member, Task task) {
        this.member = member;
        this.task = task;
    }
}
