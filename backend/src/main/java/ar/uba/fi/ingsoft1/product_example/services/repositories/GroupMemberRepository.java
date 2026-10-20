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

    List<GroupMember> findByUsername(String username);

    List<GroupMember> findByUsernameAndGroup_NameContainingIgnoreCase(String username, String namePart);

    List<GroupMember> findByGroupIdAndRoleIn(Long groupId, Collection<GroupRole> roles);

    Optional<GroupMember> findByGroupIdAndUsername(Long groupId, String username);

    boolean existsByGroupIdAndUsername(Long groupId, String username);
}
