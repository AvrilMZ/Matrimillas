package ar.uba.fi.ingsoft1.product_example.groups;

import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;

    public List<GroupDTO> getGroups(GroupSearchDTO filter) {
        return groupRepository.findByNameContainingIgnoreCase(filter.name().orElse("")).stream()
                .map(GroupDTO::new)
                .toList();
    }

    public Optional<GroupDTO> getGroupById(long id) {
        return groupRepository.findById(id).map(GroupDTO::new);
    }

    public Group findById(Long groupId) {
        return groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
    }

    public GroupDTO createGroup(GroupCreateDTO data, String creatorUsername) {
        Group group = groupRepository.save(new Group(data.name().trim(), creatorUsername));
        groupMemberRepository.save(new GroupMember(group, creatorUsername, GroupRole.ADMIN));
        return new GroupDTO(group);
    }

    public List<GroupMemberDTO> getMembers(long groupId) {
        if (!groupRepository.existsById(groupId)) {
            throw new IllegalArgumentException("Grupo no encontrado: " + groupId);
        }
        return groupMemberRepository.findByGroupId(groupId).stream()
                .map(GroupMemberDTO::new)
                .toList();
    }
}
