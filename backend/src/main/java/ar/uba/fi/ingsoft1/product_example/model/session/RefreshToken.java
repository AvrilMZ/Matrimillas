package ar.uba.fi.ingsoft1.product_example.model.session;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@NoArgsConstructor
@AllArgsConstructor
public class RefreshToken {
    @Id
    @Column(name = "token")
    @Getter
    private String value;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    @Getter
    private User user;

    @Column(nullable = false)
    private Instant expiresAt;

    public boolean isValid() {
        return expiresAt.isAfter(Instant.now());
    }
}
