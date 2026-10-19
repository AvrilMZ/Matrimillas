package ar.uba.fi.ingsoft1.product_example.model.user;

import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.Collection;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.NonNull;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

@Entity(name = "users")
@Table(
        uniqueConstraints = {
            @UniqueConstraint(name = "uk_users_username", columnNames = "username"),
            @UniqueConstraint(name = "uk_users_email", columnNames = "email")
        })
@NoArgsConstructor
public class User implements UserDetails, UserCredentials {

    @Id
    @GeneratedValue
    private Long id;

    @Column(nullable = false)
    @Getter
    private String username;

    @Column(nullable = false)
    @Getter
    @Setter
    private String password;

    @Column(nullable = false)
    @Getter
    @Setter
    private String displayName;

    @Column(nullable = false)
    @Getter
    @Setter
    private String email;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    @Getter
    private UserRole role;

    @Column(nullable = false)
    @Getter
    private int balance = 0;

    public User(String username, String displayName, String email, String password, UserRole role) {
        this.username = username;
        this.displayName = displayName;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    void updateProfile(String displayName, String email) {
        this.displayName = displayName;
        this.email = email;
    }

    public void credit(int amount) {
        this.balance += amount;
    }

    public void debit(int amount, int debtLimit) throws DebtLimitExceededException {
        int result = this.balance - amount;
        if (result < -debtLimit) {
            throw new DebtLimitExceededException(-debtLimit - result);
        }
        this.balance = result;
    }

    @Override
    public String username() {
        return this.username;
    }

    @Override
    public String password() {
        return this.password;
    }

    @Override
    public @NonNull Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.toStringWithPrefix()));
    }
}
