package ar.uba.fi.ingsoft1.product_example.groups;

import ar.uba.fi.ingsoft1.product_example.common.exception.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.groups.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.user.User;
import ar.uba.fi.ingsoft1.product_example.user.UserService;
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

    public Group findById(Long groupId) {
        return groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
    }

    public GroupDTO createGroup(GroupCreateDTO data, String creatorUsername) {
        Group group = groupRepository.save(new Group(data.name().trim(), creatorUsername));
        groupMemberRepository.save(new GroupMember(group, creatorUsername, GroupRole.ADMIN));
        return new GroupDTO(group);
    }

    public List<GroupMemberDTO> getMembers(long groupId) {
        findById(groupId);
        return groupMemberRepository.findByGroupId(groupId).stream()
                .map(GroupMemberDTO::new)
                .toList();
    }

    public void inviteMember(long groupId, String inviterUsername, String identifier) {
        Group group = findById(groupId);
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
