package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.model.group.invitation.GroupInvitationService;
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
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserService userService;
    private final GroupInvitationService groupInvitationService;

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

    public void inviteMember(long groupId, String inviterUsername, String identifier) throws GroupNotFoundException {
        Group group = findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        GroupMember inviter = groupMemberRepository
                .findByGroupIdAndUsername(groupId, inviterUsername)
                .orElseThrow(() -> new AccessDeniedException("Only a group administrator can invite members"));
        if (!inviter.isAdmin()) {
            throw new AccessDeniedException("Only a group administrator can invite members");
        }

        User invitedUser = userService
                .findByIdentifier(identifier)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "There is no user with that username or email"));
        if (groupMemberRepository.existsByGroupIdAndUsername(groupId, invitedUser.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The user already belongs to the group");
        }

        groupInvitationService.createInvite(group, inviterUsername, invitedUser);
    }
}
