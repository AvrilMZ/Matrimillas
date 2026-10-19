package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.*;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.GroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import java.util.List;
import java.util.Optional;

public interface GroupService {

    List<GroupDTO> getGroupsVisibleToUserAsDTO(GroupSearchDTO filter, String username);

    boolean groupMemberHasRole(long groupId, String username, GroupRole role);

    GroupCategoryDTO getGroupCategoryForUser(long groupId, String categoryName, String requesterUsername)
            throws NoSuchEntityException, MissingPermissionsException;

    List<GroupCategoryDTO> getGroupCategoriesForUser(long groupId, String requesterUsername)
            throws NoSuchEntityException, MissingPermissionsException;

    GroupCategoryDTO updateGroupCategoryAsDTO(
            long groupId, String categoryName, ModifyGroupCategory groupCategoryDTO, String requesterUsername)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException;

    Optional<GroupDTO> getGroupByIdForUser(long id, String username) throws MissingPermissionsException;

    GroupDTO createGroupAsGroupDTO(GroupCreateDTO data, String creatorUsername) throws UserNotFoundException;

    List<GroupMemberDTO> getMembersAsGroupMemberDTO(long groupId, String username)
            throws GroupNotFoundException, MissingPermissionsException;

    void inviteMember(long groupId, String inviterUsername, String identifier)
            throws UserNotFoundException, GroupNotFoundException, InsufficientGroupPermissionsException;

    GroupCategoryDTO createGroupCategoryAsDTO(
            long groupId, CreateGroupCategoryDTO groupCategoryDTO, String creatorUsername)
            throws NoSuchEntityException, DuplicateEntityException, MissingPermissionsException;

    GroupMemberDTO changeMemberRole(long groupId, String requesterUsername, String targetUsername, GroupRole newRole)
            throws GroupNotFoundException, MissingPermissionsException, MemberNotFoundException,
                    AdminRoleConflictException;

    void changeDebtLimit(long groupId, String requesterUsername, int debtLimit)
            throws GroupNotFoundException, MissingPermissionsException;
}
