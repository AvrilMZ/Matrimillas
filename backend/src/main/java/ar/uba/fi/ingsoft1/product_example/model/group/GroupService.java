package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupMemberDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupSearchDTO;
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
    private final UserService userService;

    public List<GroupDTO> getGroups(GroupSearchDTO filter) {
        return groupRepository.findByNameContainingIgnoreCase(filter.name().orElse("")).stream()
                .map(GroupDTO::new)
                .toList();
    }

    public Optional<GroupDTO> getGroupById(long id) {
        return groupRepository.findById(id).map(GroupDTO::new);
    }

    public Optional<Group> findById(Long groupId) {
        return groupRepository.findById(groupId);
    }

    @Transactional
    public GroupDTO createGroup(GroupCreateDTO data, String creatorUsername) throws UserNotFoundException {
        User creator = userService
                .findByUsername(creatorUsername)
                .orElseThrow(() -> new UserNotFoundException(creatorUsername));
        Group group = groupRepository.save(new Group(data.name().trim(), creator.getUsername()));
        groupMemberRepository.save(new GroupMember(group, creator.getUsername(), GroupRole.ADMIN));
        return new GroupDTO(group);
    }

    public List<GroupMemberDTO> getMembers(long groupId) throws GroupNotFoundException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
        return groupMemberRepository.findByGroupId(groupId).stream()
                .map(GroupMemberDTO::new)
                .toList();
    }
}
