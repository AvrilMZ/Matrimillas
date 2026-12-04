package ar.uba.fi.ingsoft1.product_example.model.task.valuation;

import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(
        name = "historical_task_valuations",
        uniqueConstraints =
                @UniqueConstraint(
                        columnNames = {"task_id", "closing_time"},
                        name = "historical_task_valuation_natural_key"))
@NoArgsConstructor
@Getter
public class HistoricalTaskValuation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(name = "closing_time", nullable = false)
    private Instant closingTime;

    // "value" is a reserved word in some databases (H2, for instance), so the column is renamed
    @Column(name = "task_value", nullable = false)
    private double value;

    public HistoricalTaskValuation(Task task, Instant closingTime, double value) {
        this.task = task;
        this.closingTime = closingTime;
        this.value = value;
    }
}
