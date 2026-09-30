package ar.uba.fi.ingsoft1.product_example.model.group.invitation;

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import jakarta.persistence.*;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(
        name = "group_invitations",
        uniqueConstraints = @UniqueConstraint(name = "uk_group_invitation_token_hash", columnNames = "token_hash"))
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GroupInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(name = "inviter_username", nullable = false)
    private String inviterUsername;

    @Column(name = "invited_username", nullable = false)
    private String invitedUsername;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    public GroupInvitation(
            Group group, String inviterUsername, String invitedUsername, String tokenHash, Instant expiresAt) {
        this.group = group;
        this.inviterUsername = inviterUsername;
        this.invitedUsername = invitedUsername;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
    }

    public boolean isExpiredAt(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean isAccepted() {
        return acceptedAt != null;
    }

    public void accept(Instant acceptedAt) {
        this.acceptedAt = acceptedAt;
    }
}
