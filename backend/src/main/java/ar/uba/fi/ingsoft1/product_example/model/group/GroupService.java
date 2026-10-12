package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
@NullMarked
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

    public List<GroupDTO> getGroupsVisibleToUser(GroupSearchDTO filter, String username) {
        return groupMemberRepository
                .findByUsernameAndGroup_NameContainingIgnoreCase(
                        username, filter.name().orElse(""))
                .stream()
                .map(GroupMember::getGroup)
                .map(GroupDTO::new)
                .toList();
    }

    public Optional<GroupDTO> getGroupById(long id, String username) throws MissingPermissionsException {
        Optional<Group> group = groupRepository.findById(id);
        if (group.isEmpty()) {
            return Optional.empty();
        }
        requireMember(id, username);
        return group.map(GroupDTO::new);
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

    public List<GroupMemberDTO> getMembers(long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
        requireMember(groupId, username);
        return groupMemberRepository.findByGroupId(groupId).stream()
                .map(GroupMemberDTO::new)
                .toList();
    }

    public void inviteMember(long groupId, String inviterUsername, String identifier)
            throws GroupNotFoundException, MissingPermissionsException {
        Group group = findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        requireAdmin(groupId, inviterUsername);

        User invitedUser = userService
                .findByIdentifier(identifier)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "There is no user with that username or email"));
        if (groupMemberRepository.existsByGroupIdAndUsername(groupId, invitedUser.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The user already belongs to the group");
        }

        groupInvitationService.createInvite(group, inviterUsername, invitedUser);
    }

    public GroupMember requireMember(long groupId, String username) throws MissingPermissionsException {
        return groupMemberRepository
                .findByGroupIdAndUsername(groupId, username)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));
    }

    public GroupMember requireAdmin(long groupId, String username) throws MissingPermissionsException {
        GroupMember member = requireMember(groupId, username);
        if (!member.canManageGroup()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Only the admin of the group can do this action");
        }
        return member;
    }

    public GroupMember requireReviewer(long groupId, String username) throws MissingPermissionsException {
        GroupMember member = requireMember(groupId, username);
        if (!member.canReview()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Admin or Reviewer role is required.");
        }
        return member;
    }

    public GroupMemberDTO changeMemberRole(
            long groupId, String requesterUsername, String targetUsername, GroupRole newRole)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }

        requireAdmin(groupId, requesterUsername);

        GroupMember target = groupMemberRepository
                .findByGroupIdAndUsername(groupId, targetUsername)
                .orElseThrow(() -> new MemberNotFoundException(groupId, targetUsername));

        if (target.isAdmin()) {
            throw new AdminRoleConflictException("The admin role cannot be modified");
        }

        if (newRole == GroupRole.ADMIN) {
            throw new AdminRoleConflictException("The ADMIN role cannot be assigned to another member");
        }

        target.changeRole(newRole);
        return new GroupMemberDTO(groupMemberRepository.save(target));
    }
}
