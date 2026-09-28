package ar.uba.fi.ingsoft1.product_example.model.group;

import jakarta.persistence.*;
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

    public Group(String name, String usernameCreator) {
        this.name = name;
        this.usernameCreator = usernameCreator;
    }

    public boolean wasCreatedBy(String username) {
        return this.usernameCreator.equals(username);
    }
}
