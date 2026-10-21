package ar.uba.fi.ingsoft1.product_example.model.task;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "task_participants",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_task_participant",
                        columnNames = {"task_id", "group_member_id"}))
@Getter
@NoArgsConstructor
public class TaskParticipant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "task_id", nullable = false, updatable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_member_id", nullable = false, updatable = false)
    private GroupMember participant;

    @Column(nullable = false, updatable = false)
    private Instant assignedAt = Instant.now();

    @Column(nullable = false)
    private long pointsAwarded;

    public TaskParticipant(Task task, GroupMember participant) {
        this.task = task;
        this.participant = participant;
    }

    public void awardPoints(long points) {
        this.pointsAwarded = points;
    }
}
