package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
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

    List<GroupMember> findByGroupId(Long groupId);

    List<GroupMember> findByUserId(Long userId);

    @Query(
            """
    SELECT gm
    FROM GroupMember gm
    JOIN gm.user u
    WHERE gm.group.id = :groupId
      AND u.username = :username
    """)
    Optional<GroupMember> findByGroupIdAndUsername(@Param("groupId") Long groupId, @Param("username") String username);

    List<GroupMember> findByUserIdAndGroup_NameContainingIgnoreCase(Long userId, String namePart);

    List<GroupMember> findByGroupIdAndRoleIn(Long groupId, Collection<GroupRole> roles);

    Optional<GroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

    boolean existsByGroupIdAndUserId(Long groupId, Long userId);
}
