package ar.uba.fi.ingsoft1.product_example.groups;

import ar.uba.fi.ingsoft1.product_example.user.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public List<GroupDTO> getGroups(GroupSearchDTO filter) {
        return groupRepository.findByNameContainingIgnoreCase(filter.name().orElse(""))
                .stream()
                .map(GroupDTO::new)
                .toList();
    }

    public Optional<GroupDTO> getGroupById(long id) {
        return groupRepository.findById(id).map(GroupDTO::new);
    }

    public GroupDTO createGroup(GroupCreateDTO data, User creator) {
        Group group = groupRepository.save(new Group(data.name().trim()));
        groupMemberRepository.save(new GroupMember(group, creator, GroupRole.ADMIN));
        return new GroupDTO(group);
    }

    public List<GroupMemberDTO> getMembers(long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new IllegalArgumentException("Grupo no encontrado: " + groupId);
        }
        return groupMemberRepository.findByGroupId(groupId)
                .stream()
                .map(GroupMemberDTO::new)
                .toList();
    }
}