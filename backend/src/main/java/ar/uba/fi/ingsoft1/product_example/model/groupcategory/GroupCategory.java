package ar.uba.fi.ingsoft1.product_example.model.groupcategory;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import lombok.*;

@Entity
@Table(
        name = "group_category",
        uniqueConstraints = {
            @UniqueConstraint(
                    name = "group_category_natural_key",
                    columnNames = {"group_id", "name"})
        },
        check =
                @CheckConstraint(
                        name = "group_category_max_submissions_at_least_1",
                        constraint = "max_submissions >= 1"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupCategory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    @Setter
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false, referencedColumnName = "id", updatable = false)
    private Group group;

    @Min(value = 1)
    @Setter
    private Integer maxSubmissions;

    @Setter
    private Duration cooldown;

    @OneToMany(mappedBy = "groupCategory", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    public GroupCategory(Group group, String name) {
        this.group = group;
        this.name = name;
    }
}
