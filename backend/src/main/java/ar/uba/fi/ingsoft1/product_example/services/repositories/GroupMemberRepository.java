package ar.uba.fi.ingsoft1.product_example.services.repositories;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

    List<GroupMember> findByGroupId(Long groupId);

    List<GroupMember> findByUsername(String username);

    List<GroupMember> findByUsernameAndGroup_NameContainingIgnoreCase(String username, String namePart);

    List<GroupMember> findByGroupIdAndRoleIn(Long groupId, Collection<GroupRole> roles);

    Optional<GroupMember> findByGroupIdAndUsername(Long groupId, String username);

    boolean existsByGroupIdAndUsername(Long groupId, String username);
}
