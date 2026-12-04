package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardEntryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import java.util.List;
import java.util.Optional;

public interface GroupService {
    Optional<Group> findById(long groupId);

    GroupMember requireMember(long groupId, Long userId) throws MissingPermissionsException;

    GroupMember requireAdmin(long groupId, Long userId) throws MissingPermissionsException;

    GroupMember requireReviewer(long groupId, Long userId) throws MissingPermissionsException;

    List<GroupDTO> getGroupsVisibleToUserAsDTO(GroupSearchDTO filter, Long userId);

    boolean groupMemberHasRole(long groupId, Long userId, GroupRole role);

    GroupCategoryDTO getGroupCategoryForUser(long groupId, String categoryName, Long requesterId)
            throws NoSuchEntityException, MissingPermissionsException;

    List<GroupCategoryDTO> getGroupCategoriesForUser(long groupId, Long requesterId)
            throws NoSuchEntityException, MissingPermissionsException;

    GroupCategoryDTO updateGroupCategoryAsDTO(
            long groupId, String categoryName, ModifyGroupCategory groupCategoryDTO, Long requesterId)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException;

    Optional<GroupDTO> getGroupByIdForUser(long id, Long userId) throws MissingPermissionsException;

    GroupDTO createGroupAsGroupDTO(GroupCreateDTO data, Long creatorId) throws UserNotFoundException;

    List<GroupMemberDTO> getMembersAsGroupMemberDTO(long groupId, Long userId)
            throws GroupNotFoundException, MissingPermissionsException;

    List<LeaderboardEntryDTO> getLeaderboard(long groupId, long requesterId)
            throws GroupNotFoundException, MissingPermissionsException;

    void inviteMember(long groupId, Long inviterId, Long invitedId)
            throws UserNotFoundException, GroupNotFoundException, InsufficientGroupPermissionsException,
                    ConflictException;

    GroupCategoryDTO createGroupCategoryAsDTO(long groupId, CreateGroupCategoryDTO groupCategoryDTO, Long creatorId)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException;

    GroupMemberDTO changeMemberRole(long groupId, Long requesterId, Long targetId, GroupRole newRole)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException;

    void changeDebtLimit(long groupId, long userId, int debtLimit)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException;

    void changePointsValidity(long groupId, long userId, Integer days)
            throws GroupNotFoundException, MissingPermissionsException, ConflictException;
}
