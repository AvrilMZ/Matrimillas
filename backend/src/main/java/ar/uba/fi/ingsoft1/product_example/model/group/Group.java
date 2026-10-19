package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.task.Task;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "groups")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Group {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(name = "created_by_username", nullable = false)
    private String usernameCreator;

    @Column(name = "debt_limit", nullable = false)
    private int debtLimit = 0;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<GroupCategory> categories = new ArrayList<>();

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<Task> tasks = new ArrayList<>();

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    private List<GroupMember> members = new ArrayList<>();

    public Group(String name, String usernameCreator) {
        this.name = name;
        this.usernameCreator = usernameCreator;
    }

    public boolean wasCreatedBy(String username) {
        return this.usernameCreator.equals(username);
    }

    public void changeDebtLimit(int debtLimit) {
        this.debtLimit = debtLimit;
    }

    public GroupCategory addCategory(String categoryName) {
        var category = new GroupCategory(this, categoryName);
        categories.add(category);
        return category;
    }
}
