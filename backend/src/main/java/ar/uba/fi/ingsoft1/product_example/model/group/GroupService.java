package ar.uba.fi.ingsoft1.product_example.model.group;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategoryMapper;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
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

    public List<GroupDTO> getGroupsVisibleToUserAsDTO(GroupSearchDTO filter, String username) {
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

    public void changeDebtLimit(long groupId, String requesterUsername, int debtLimit)
            throws GroupNotFoundException, MissingPermissionsException {
        Group group = findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        requireAdmin(groupId, requesterUsername);
        group.changeDebtLimit(debtLimit);
    }

    public GroupCategoryDTO getGroupCategoryForUser(long groupId, String categoryName, String requesterUsername)
            throws NoSuchEntityException, MissingPermissionsException {
        requireMember(groupId, requesterUsername);
        GroupCategory category = getGroupCategory(groupId, categoryName);
        return GroupCategoryMapper.mapToGroupCategoryDTO(category);
    }

    GroupCategory getGroupCategory(long groupId, String categoryName) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        return group.getCategories().stream()
                .filter(cat -> cat.getName().equalsIgnoreCase(categoryName))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(categoryName));
    }

    public List<GroupCategoryDTO> getGroupCategoriesForUser(long groupId, String requesterUsername)
            throws NoSuchEntityException, MissingPermissionsException {
        requireMember(groupId, requesterUsername);
        return getGroupCategories(groupId).stream()
                .map(GroupCategoryMapper::mapToGroupCategoryDTO)
                .toList();
    }

    List<GroupCategory> getGroupCategories(long groupId) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        return group.getCategories();
    }

    public GroupCategoryDTO createGroupCategoryAsDTO(
            long groupId, CreateGroupCategoryDTO groupCategoryDTO, String creatorUsername)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {
        requireAdmin(groupId, creatorUsername);
        GroupCategory newCategory = createGroupCategory(groupId, groupCategoryDTO);
        return GroupCategoryMapper.mapToGroupCategoryDTO(newCategory);
    }

    GroupCategory createGroupCategory(long groupId, CreateGroupCategoryDTO groupCategoryDTO)
            throws NoSuchEntityException, DuplicateEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));

        var exists = group.getCategories().stream()
                .anyMatch(category -> category.getName().equalsIgnoreCase(groupCategoryDTO.name()));

        if (exists) throw new DuplicateEntityException(groupCategoryDTO.name());

        var newCategory = group.addCategory(groupCategoryDTO.name());
        newCategory.setMaxSubmissions(groupCategoryDTO.maxSubmissions().orElse(null));
        newCategory.setCooldown(groupCategoryDTO.cooldown().orElse(null));
        groupRepository.save(group);
        return newCategory;
    }

    public boolean groupMemberHasRole(long groupId, String username, GroupRole role) {
        return groupMemberRepository
                .findByGroupIdAndUsername(groupId, username)
                .map(member -> member.getRole().compareTo(role) <= 0)
                .orElse(false);
    }

    public GroupCategoryDTO updateGroupCategoryAsDTO(
            long groupId, String categoryName, ModifyGroupCategory groupCategoryDTO, String requesterUsername)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {
        requireAdmin(groupId, requesterUsername);
        GroupCategory updatedCategory = updateGroupCategory(groupId, categoryName, groupCategoryDTO);
        return GroupCategoryMapper.mapToGroupCategoryDTO(updatedCategory);
    }

    GroupCategory updateGroupCategory(long groupId, String categoryName, ModifyGroupCategory groupCategoryDTO)
            throws NoSuchEntityException, DuplicateEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));

        var isDuplicateName = groupCategoryDTO.name().isPresent()
                && group.getCategories().stream()
                        .anyMatch(cat -> cat.getName()
                                        .equalsIgnoreCase(
                                                groupCategoryDTO.name().get())
                                && !cat.getName().equalsIgnoreCase(categoryName));

        if (isDuplicateName)
            throw new DuplicateEntityException(groupCategoryDTO.name().get());

        var category = group.getCategories().stream()
                .filter(cat -> cat.getName().equalsIgnoreCase(categoryName))
                .findFirst()
                .orElseThrow(() -> new NoSuchEntityException(categoryName));

        groupCategoryDTO.name().ifPresent(category::setName);
        groupCategoryDTO.maxSubmissions().ifPresent(category::setMaxSubmissions);
        groupCategoryDTO.cooldown().ifPresent(category::setCooldown);

        groupRepository.save(group);
        return category;
    }
}
