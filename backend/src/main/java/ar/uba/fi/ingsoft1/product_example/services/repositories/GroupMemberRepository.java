package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardRowDTO;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    @Query(
            """
            select member
            from GroupMember member
            where member.id = :id
            """)
    Optional<GroupMember> findByIdForUpdate(@Param("id") Long id);

    List<GroupMember> findByGroupIdAndActiveTrue(Long groupId);

    List<GroupMember> findByUserIdAndActiveTrue(Long userId);

    List<GroupMember> findByActiveTrue();

    @Query(
            """
    SELECT gm
    FROM GroupMember gm
    JOIN gm.user u
    WHERE gm.group.id = :groupId
      AND u.username = :username
      AND gm.active = true
    """)
    Optional<GroupMember> findByGroupIdAndUsernameAndActiveTrue(
            @Param("groupId") Long groupId, @Param("username") String username);

    List<GroupMember> findByUserIdAndGroup_NameContainingIgnoreCaseAndActiveTrue(Long userId, String namePart);

    List<GroupMember> findByGroupIdAndRoleInAndActiveTrue(Long groupId, Collection<GroupRole> roles);

    Optional<GroupMember> findByGroupIdAndUserIdAndActiveTrue(Long groupId, Long userId);

    Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserIdAndActiveTrue(Long groupId, Long userId);

    long countByGroupIdAndActiveTrue(Long groupId);

    @Query(
            "select count(distinct member.group.id) from GroupMember member "
                    + "where member.active = true and member.group.status <> ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus.DISSOLVED")
    long countDistinctGroupsWithActiveMembers();

    @Query(
            "select coalesce(sum(member.balance), 0.0) from GroupMember member "
                    + "where member.active = true and member.group.status <> ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus.DISSOLVED")
    double sumBalances();

    @Query("select coalesce(sum(member.balance), 0.0) from GroupMember member "
            + "where member.active = true and member.user.id = :userId "
            + "and member.group.status <> ar.uba.fi.ingsoft1.product_example.model.group.GroupStatus.DISSOLVED")
    double sumBalancesByUserId(@Param("userId") Long userId);

    @Query(
            """
    select new ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardRowDTO(
        member.user.id,
        member.user.username,
        member.user.displayName,
        coalesce(sum(participant.pointsAwarded), 0)
    )
    from GroupMember member
    left join TaskParticipant participant
        on participant.participant = member
        and participant.task.group.id = :groupId
    where member.group.id = :groupId
      and member.active = true
    group by member.user.id, member.user.username, member.user.displayName
    order by coalesce(sum(participant.pointsAwarded), 0) desc, member.user.displayName asc
    """)
    List<LeaderboardRowDTO> findLeaderboardByGroupId(@Param("groupId") long groupId);
}
