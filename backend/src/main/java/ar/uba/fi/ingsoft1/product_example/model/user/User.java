package ar.uba.fi.ingsoft1.product_example.model.user;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.MonthDay;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import lombok.*;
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
    @Getter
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
    @Enumerated(EnumType.STRING)
    @Getter
    private UserStatus status = UserStatus.ACTIVE;

    @Column(name = "deleted_at")
    @Getter
    private Instant deletedAt;

    @Column(nullable = false)
    @Getter
    private double balance = 0;

    @Column(name = "birth_date")
    @Getter
    private LocalDate birthDate;

    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    @Getter
    private List<GroupMember> groups = new ArrayList<>();

    public User(
            String username, String displayName, String email, String password, UserRole role, LocalDate birthDate) {
        this.username = username;
        this.displayName = displayName;
        this.email = email;
        this.password = password;
        this.role = role;
        this.birthDate = birthDate;
    }

    public boolean isBirthdayOn(LocalDate date) {
        return birthDate != null
                && MonthDay.from(birthDate).atYear(date.getYear()).equals(date);
    }

    void updateProfile(String displayName, String email) {
        this.displayName = displayName;
        this.email = email;
    }

    public void credit(double amount) {
        this.balance += amount;
    }

    public void losePoints(double amount) {
        this.balance -= amount;
    }

    public void promoteToSuperAdmin() {
        this.role = UserRole.SUPERADMIN;
    }

    public void suspend() {
        this.status = UserStatus.SUSPENDED;
    }

    public void reactivate() {
        if (isDeleted()) {
            throw new IllegalStateException("Deleted users cannot be reactivated");
        }
        this.status = UserStatus.ACTIVE;
    }

    public void markDeleted(String anonymizedUsername, String anonymizedEmail) {
        this.username = anonymizedUsername;
        this.email = anonymizedEmail;
        this.status = UserStatus.DELETED;
        this.deletedAt = Instant.now();
    }

    public boolean isDeleted() {
        return status == UserStatus.DELETED;
    }

    public void debit(double amount, int debtLimit) throws DebtLimitExceededException {
        double result = this.balance - amount;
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

    @Override
    public boolean isEnabled() {
        return status == UserStatus.ACTIVE;
    }
}
