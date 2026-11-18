package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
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
import java.util.stream.IntStream;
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
                .filter(group -> !group.isDissolved())
                .toList();
    }

    private void requireNotDissolved(Group group) {
        if (group.isDissolved()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The group is dissolved");
        }
    }

    @Override
    public GroupMember requireMember(long groupId, Long userId) throws MissingPermissionsException {
        GroupMember member = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));
        requireNotDissolved(member.getGroup());
        return member;
    }

    @Override
    public GroupMember requireAdmin(long groupId, Long userId) throws MissingPermissionsException {
        GroupMember member = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));
        requireNotDissolved(member.getGroup());
        if (!member.canManageGroup()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Only the admin of the group can do this action");
        }
        return member;
    }

    @Override
    public GroupMember requireReviewer(long groupId, Long userId) throws MissingPermissionsException {
        GroupMember member = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .orElseThrow(() -> new InsufficientGroupPermissionsException("The user doesn't belong to the group"));
        requireNotDissolved(member.getGroup());
        if (!member.canReview()) {
            throw new InsufficientGroupPermissionsException(
                    "Insufficient Permissions: Admin or Reviewer role is required.");
        }
        return member;
    }

    @Override
    public List<GroupCategoryDTO> getGroupCategoriesForUser(long groupId, Long requesterId)
            throws NoSuchEntityException, MissingPermissionsException {
        requireMember(groupId, requesterId);
        return getGroupCategories(groupId).stream()
                .map(GroupCategoryMapper::mapToGroupCategoryDTO)
                .toList();
    }

    Optional<Group> findById(long groupId) {
        return groupRepository.findById(groupId);
    }

    @Override
    public List<GroupDTO> getGroupsVisibleToUserAsDTO(GroupSearchDTO filter, Long userId) {
        return groupMemberRepository
                .findByUserIdAndGroup_NameContainingIgnoreCaseAndActiveTrue(
                        userId, filter.name().orElse(""))
                .stream()
                .map(GroupMember::getGroup)
                .filter(group -> !group.isDissolved())
                .map(GroupMapper::toGroupDTO)
                .toList();
    }

    @Override
    public GroupDTO createGroupAsGroupDTO(GroupCreateDTO data, Long creatorId) throws UserNotFoundException {
        return GroupMapper.toGroupDTO(createGroup(data, creatorId));
    }

    Group createGroup(GroupCreateDTO data, Long creatorId) throws UserNotFoundException {
        User creator = userService.findById(creatorId);
        var group = new Group(data.name().trim(), creator);
        group.addCategory(DEFAULT_TASK_CATEGORY);
        group = groupRepository.save(group);
        groupMemberRepository.save(new GroupMember(group, creator, GroupRole.ADMIN));
        return group;
    }

    @Override
    public List<GroupMemberDTO> getMembersAsGroupMemberDTO(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException {
        requireMember(groupId, userId);
        return getMembers(groupId).stream().map(GroupMapper::toGroupMemberDTO).toList();
    }

    List<GroupMember> getMembers(long groupId) throws GroupNotFoundException {
        if (!groupRepository.existsById(groupId)) throw new GroupNotFoundException(groupId);
        return groupMemberRepository.findByGroupIdAndActiveTrue(groupId).stream()
                .toList();
    }

    @Override
    public List<LeaderboardEntryDTO> getLeaderboard(long groupId, long requesterId)
            throws GroupNotFoundException, MissingPermissionsException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }

        requireMember(groupId, requesterId);

        List<LeaderboardRowDTO> rows = groupMemberRepository.findLeaderboardByGroupId(groupId);

        return IntStream.range(0, rows.size())
                .mapToObj(i -> new LeaderboardEntryDTO(
                        i + 1,
                        rows.get(i).username(),
                        rows.get(i).displayName(),
                        rows.get(i).points()))
                .toList();
    }

    @Override
    public GroupMemberDTO changeMemberRole(long groupId, Long requesterId, Long targetId, GroupRole newRole)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }

        requireAdmin(groupId, requesterId);

        GroupMember target = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, targetId)
                .orElseThrow(() -> new MemberNotFoundException(groupId, String.valueOf(targetId)));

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
    public void changeDebtLimit(long groupId, long userId, int debtLimit)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        requireNotDissolved(group);
        requireAdmin(groupId, userId);
        group.changeDebtLimit(debtLimit);
    }

    @Override
    public void changePointsValidity(long groupId, long userId, Integer days)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        requireNotDissolved(group);
        requireAdmin(groupId, userId);
        group.changePointsValidity(days);
    }

    public GroupCategoryDTO getGroupCategoryForUser(long groupId, String categoryName, Long requesterId)
            throws NoSuchEntityException, MissingPermissionsException {
        requireMember(groupId, requesterId);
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
            long groupId, CreateGroupCategoryDTO groupCategoryDTO, Long creatorId)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {
        requireAdmin(groupId, creatorId);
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
    public boolean groupMemberHasRole(long groupId, Long userId, GroupRole role) {
        return groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, userId)
                .map(member -> member.getRole().compareTo(role) <= 0)
                .orElse(false);
    }

    @Override
    public GroupCategoryDTO updateGroupCategoryAsDTO(
            long groupId, String categoryName, ModifyGroupCategory groupCategoryDTO, Long requesterId)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException {
        requireAdmin(groupId, requesterId);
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
    public Optional<GroupDTO> getGroupByIdForUser(long id, Long userId) throws MissingPermissionsException {
        Optional<Group> group = groupRepository.findById(id);
        if (group.isEmpty()) {
            return Optional.empty();
        }
        requireMember(id, userId);
        return group.map(GroupMapper::toGroupDTO);
    }

    @Override
    public void inviteMember(long groupId, Long inviterId, Long invitedId)
            throws UserNotFoundException, GroupNotFoundException, InsufficientGroupPermissionsException,
                    ConflictException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        requireNotDissolved(group);
        GroupMember inviter = groupMemberRepository
                .findByGroupIdAndUserIdAndActiveTrue(groupId, inviterId)
                .orElseThrow(() ->
                        new InsufficientGroupPermissionsException("Only a group administrator can invite members"));

        if (!inviter.isAdmin()) {
            throw new InsufficientGroupPermissionsException("Only a group administrator can invite members");
        }

        User invitedUser = userService.findById(invitedId);
        if (groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(groupId, invitedId)) {
            // FIXME use a domain exception
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The user already belongs to the group");
        }

        groupInvitationService.createInvite(inviter, invitedUser);
    }
}
