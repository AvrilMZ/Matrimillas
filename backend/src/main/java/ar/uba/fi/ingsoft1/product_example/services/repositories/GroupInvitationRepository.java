package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupInvitation;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupInvitationRepository extends JpaRepository<GroupInvitation, Long> {
    Optional<GroupInvitation> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            """
            select invitation from GroupInvitation invitation
            where invitation.tokenHash = :tokenHash
            """)
    Optional<GroupInvitation> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Query(
            """
            select case when count(i) > 0 then true else false end
            from GroupInvitation i
            where i.inviterUser.group.id = :groupId
              and i.invitedUser.id = :invitedId
              and i.acceptedAt is null
              and i.expiresAt > :now
            """)
    boolean existsPendingInvitation(
            @Param("groupId") Long groupId, @Param("invitedId") Long invitedId, @Param("now") Instant now);

    @Query(
            """
            select i from GroupInvitation i
            where i.inviterUser.group.id = :groupId
              and i.acceptedAt is null
              and i.expiresAt > :now
            """)
    List<GroupInvitation> findPendingByGroupId(@Param("groupId") Long groupId, @Param("now") Instant now);
}
