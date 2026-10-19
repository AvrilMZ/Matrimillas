package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategoryMapper;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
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
public class GroupServiceImpl implements GroupService {
    private static final String DEFAULT_TASK_CATEGORY = "Tareas del hogar";

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserServiceImpl userService;
    private final GroupInvitationService groupInvitationService;

    List<Group> getGroups(GroupSearchDTO filter) {
        return groupRepository.findByNameContainingIgnoreCase(filter.name().orElse("")).stream()
                .toList();
    }

    @Override
    public List<GroupCategoryDTO> getGroupCategoriesForUser(long groupId, String requesterUsername)
            throws NoSuchEntityException, MissingPermissionsException {
        requireMember(groupId, requesterUsername);
        return getGroupCategories(groupId).stream()
                .map(GroupCategoryMapper::mapToGroupCategoryDTO)
                .toList();
    }

    @Override
    public List<GroupDTO> getGroupsVisibleToUserAsDTO(GroupSearchDTO filter, String username) {
        return groupMemberRepository
                .findByUsernameAndGroup_NameContainingIgnoreCase(
                        username, filter.name().orElse(""))
                .stream()
                .map(GroupMember::getGroup)
                .map(GroupMapper::toGroupDTO)
                .toList();
    }

    Optional<Group> findById(Long groupId) {
        return groupRepository.findById(groupId);
    }

    @Override
    public GroupDTO createGroupAsGroupDTO(GroupCreateDTO data, String creatorUsername) throws UserNotFoundException {
        return GroupMapper.toGroupDTO(createGroup(data, creatorUsername));
    }

    Group createGroup(GroupCreateDTO data, String creatorUsername) throws UserNotFoundException {
        User creator = userService
                .findByUsername(creatorUsername)
                .orElseThrow(() -> new UserNotFoundException(creatorUsername));
        Group group = new Group(data.name().trim(), creator.getUsername());
        group.addCategory(DEFAULT_TASK_CATEGORY);
        group = groupRepository.save(group);
        groupMemberRepository.save(new GroupMember(group, creator.getUsername(), GroupRole.ADMIN));
        return group;
    }

    @Override
    public List<GroupMemberDTO> getMembersAsGroupMemberDTO(long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException {
        requireMember(groupId, username);
        return getMembers(groupId).stream().map(GroupMapper::toGroupMemberDTO).toList();
    }

    List<GroupMember> getMembers(long groupId) throws GroupNotFoundException {
        if (!groupRepository.existsById(groupId)) throw new GroupNotFoundException(groupId);
        return groupMemberRepository.findByGroupId(groupId).stream().toList();
    }

    GroupMember requireMember(long groupId, String username) throws MissingPermissionsException {
        return groupMemberRepository
                .findByGroupIdAndUsername(groupId, username)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));
    }

    GroupMember requireAdmin(long groupId, String username) throws MissingPermissionsException {
        GroupMember member = requireMember(groupId, username);
        if (!member.canManageGroup()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Only the admin of the group can do this action");
        }
        return member;
    }

    GroupMember requireReviewer(long groupId, String username) throws MissingPermissionsException {
        GroupMember member = requireMember(groupId, username);
        if (!member.canReview()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Admin or Reviewer role is required.");
        }
        return member;
    }

    @Override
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
        return GroupMapper.toGroupMemberDTO(groupMemberRepository.save(target));
    }

    @Override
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

    List<GroupCategory> getGroupCategories(long groupId) throws NoSuchEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new NoSuchEntityException(groupId));
        return group.getCategories();
    }

    @Override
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

    @Override
    public boolean groupMemberHasRole(long groupId, String username, GroupRole role) {
        return groupMemberRepository
                .findByGroupIdAndUsername(groupId, username)
                .map(member -> member.getRole().compareTo(role) <= 0)
                .orElse(false);
    }

    @Override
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

        groupCategoryDTO.name().ifPresent(newName -> {
            category.setName(newName);
        });
        groupCategoryDTO.maxSubmissions().ifPresent(category::setMaxSubmissions);
        groupCategoryDTO.cooldown().ifPresent(category::setCooldown);

        return category;
    }

    @Override
    public Optional<GroupDTO> getGroupByIdForUser(long id, String username) throws MissingPermissionsException {
        Optional<Group> group = groupRepository.findById(id);
        if (group.isEmpty()) {
            return Optional.empty();
        }
        requireMember(id, username);
        return group.map(GroupMapper::toGroupDTO);
    }

    @Override
    public void inviteMember(long groupId, String inviterUsername, String identifier)
            throws UserNotFoundException, GroupNotFoundException, InsufficientGroupPermissionsException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        GroupMember inviter = groupMemberRepository
                .findByGroupIdAndUsername(groupId, inviterUsername)
                .orElseThrow(() ->
                        new InsufficientGroupPermissionsException("Only a group administrator can invite members"));
        if (!inviter.isAdmin()) {
            throw new InsufficientGroupPermissionsException("Only a group administrator can invite members");
        }

        User invitedUser =
                userService.findByIdentifier(identifier).orElseThrow(() -> new UserNotFoundException(identifier));
        if (groupMemberRepository.existsByGroupIdAndUsername(groupId, invitedUser.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The user already belongs to the group");
        }

        groupInvitationService.createInvite(group, inviterUsername, invitedUser);
    }
}
