package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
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
    @JoinColumns({
        @JoinColumn(name = "inviter_user_id", referencedColumnName = "user_id", nullable = false),
        @JoinColumn(name = "inviter_group_id", referencedColumnName = "group_id", nullable = false)
    })
    private GroupMember inviterUser;

    @ManyToOne(optional = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "invited_user_id", nullable = true)
    private User invitedUser;

    @Column(name = "token_hash", nullable = false)
    private String tokenHash;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    /**
     * Creates an open invitation that any user can accept. The invited user is not specified.
     */
    public GroupInvitation(GroupMember inviter, String tokenHash, Instant expiresAt) {
        this(inviter, null, tokenHash, expiresAt);
    }

    /**
     * Creates a directed invitation that can only be accepted by the specified invited user.
     */
    public GroupInvitation(GroupMember inviter, User invited, String tokenHash, Instant expiresAt) {
        this.inviterUser = inviter;
        this.invitedUser = invited;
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

    public void expireNow(Instant now) {
        this.expiresAt = now;
    }

    public Group getGroup() {
        return inviterUser.getGroup();
    }

    public boolean isOpenInvite() {
        return invitedUser == null;
    }
}
