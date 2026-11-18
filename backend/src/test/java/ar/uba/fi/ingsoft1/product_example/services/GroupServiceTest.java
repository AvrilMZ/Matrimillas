package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.model.groupcategory.GroupCategory;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupSearchDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardEntryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardRowDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.CreateGroupCategoryDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.groupcategory.ModifyGroupCategory;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-47: Groups
 */
class GroupServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final String GROUP_NAME = "group_1";
    private static final String GROUP_ADMIN_USERNAME = "user_1";
    private static final Long GROUP_ADMIN = 1L;
    private static final String GROUP_MEMBER_USERNAME = "user_2";
    private static final Long GROUP_MEMBER = 2L;
    private static final String INVITED_USER_USERNAME = "user_3";
    private static final Long INVITED_USER = 3L;
    private static final String OUTSIDER_USERNAME = "user_4";
    private static final Long OUTSIDER = 4L;

    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private UserService userService;
    private GroupInvitationService groupInvitationService;

    private GroupServiceImpl groupService;

    private User admin;
    private User member;
    private User invitedUser;
    private Group group;

    @BeforeEach
    void setup() throws Exception {
        groupRepository = mock();
        groupMemberRepository = mock();
        userService = mock();
        groupInvitationService = mock();
        admin = user(GROUP_ADMIN, GROUP_ADMIN_USERNAME, "admin@test.com");
        member = user(GROUP_MEMBER, GROUP_MEMBER_USERNAME, "member@test.com");
        invitedUser = user(INVITED_USER, INVITED_USER_USERNAME, "invited@test.com");
        when(groupRepository.findById(any())).thenReturn(Optional.empty());
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(any(), any()))
                .thenReturn(Optional.empty());
        when(userService.findById(GROUP_ADMIN)).thenReturn(admin);
        when(userService.findById(GROUP_MEMBER)).thenReturn(member);
        when(userService.findById(INVITED_USER)).thenReturn(invitedUser);

        groupService =
                new GroupServiceImpl(groupRepository, groupMemberRepository, userService, groupInvitationService);

        group = new Group(GROUP_NAME, admin);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    private User user(Long id, String username, String email) {
        User user = new User(username, username, email, "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", id);
        return user;
    }

    /**
     * Looks up the creator and persists both the group and its first member.
     */
    private void stubSuccessfulCreation() throws Exception {
        when(userService.findById(GROUP_ADMIN)).thenReturn(admin);
        when(groupRepository.save(any(Group.class))).thenAnswer(call -> {
            Group saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", GROUP_ID);
            return saved;
        });
    }

    /**
     * Gives the user a role.
     */
    private GroupMember aMemberWithRole(Long username, GroupRole role) {
        User user =
                switch (username.intValue()) {
                    case 1 -> admin;
                    case 2 -> member;
                    case 3 -> invitedUser;
                    default -> user(username, "user_" + username, "user_" + username + "@test.com");
                };
        return new GroupMember(group, user, role);
    }

    /* ====== GROUP CREATION TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "The user must be able to enter a group name" and "on confirmation the
     * system must create the group and link it to the creating user"
     *
     * Test: A valid request stores the group under the given name and returns it.
     */
    @Test
    void createGroupStoresGroupWithGivenName() throws Exception {
        stubSuccessfulCreation();

        Group created = groupService.createGroup(new GroupCreateDTO(GROUP_NAME), GROUP_ADMIN);

        assertEquals(GROUP_NAME, created.getName());
    }

    /**
     * S-46 | "On confirmation the system must create the group and link it to the
     * creating user"
     *
     * Test: The stored group records who created it. The creator is not exposed in
     * GroupDTO, so the entity handed to the repository is captured instead.
     */
    @Test
    void createGroupLinksGroupToItsCreator() throws Exception {
        stubSuccessfulCreation();

        groupService.createGroup(new GroupCreateDTO(GROUP_NAME), GROUP_ADMIN);

        ArgumentCaptor<Group> savedGroup = ArgumentCaptor.forClass(Group.class);
        verify(groupRepository).save(savedGroup.capture());

        assertEquals(GROUP_ADMIN, savedGroup.getValue().getCreator().getId());
    }

    /**
     * S-46 | "The creating user must be registered as administrator/host of the group"
     *
     * Test: Creating a group also registers its creator as a member with the ADMIN role.
     */
    @Test
    void createGroupRegistersCreatorAsAdmin() throws Exception {
        stubSuccessfulCreation();

        groupService.createGroup(new GroupCreateDTO(GROUP_NAME), GROUP_ADMIN);

        ArgumentCaptor<GroupMember> savedMember = ArgumentCaptor.forClass(GroupMember.class);
        verify(groupMemberRepository).save(savedMember.capture());

        assertEquals(GROUP_ADMIN, savedMember.getValue().getUser().getId());
        assertTrue(savedMember.getValue().isAdmin());
    }

    /**
     * S-46 | "On confirmation the system must create the group and link it to the
     * creating user"
     *
     * Test: Creating a group as a user that does not exist fails and stores nothing.
     */
    @Test
    void createGroupWithMissingUserFailsWithNotFound() throws Exception {
        when(userService.findById(OUTSIDER)).thenThrow(new UserNotFoundException("user_4"));

        assertThrows(
                UserNotFoundException.class, () -> groupService.createGroup(new GroupCreateDTO(GROUP_NAME), OUTSIDER));

        verify(groupRepository, never()).save(any(Group.class));
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    /* ====== MEMBER LISTING TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "The creating user must be registered as administrator/host of the group"
     *
     * Test: The member list exposes each member's username and role.
     */
    @Test
    void getMembersReturnsMembersWithTheirRole() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndActiveTrue(GROUP_ID))
                .thenReturn(List.of(
                        aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN),
                        aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        List<GroupMember> members = groupService.getMembers(GROUP_ID);

        assertEquals(2, members.size());
        assertEquals(GROUP_ADMIN, members.get(0).getUser().getId());
        assertEquals(GroupRole.ADMIN, members.get(0).getRole());
        assertEquals(GroupRole.MEMBER, members.get(1).getRole());
    }

    /**
     * S-46 | "On confirmation the system must create the group"
     *
     * Test: Listing the members of a group that does not exist fails instead of
     * returning an empty list.
     */
    @Test
    void getMembersOfMissingGroupFailsWithNotFound() {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(GroupNotFoundException.class, () -> groupService.getMembers(MISSING_GROUP_ID));
    }

    @Test
    void nonMemberCannotListGroupMembers() {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, OUTSIDER))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.getMembersAsGroupMemberDTO(GROUP_ID, OUTSIDER));
    }

    /* ====== LEADERBOARD TESTS ====== */

    @Test
    void getLeaderboardReturnsEntriesInRepositoryOrderWithPositions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findLeaderboardByGroupId(GROUP_ID))
                .thenReturn(List.of(
                        new LeaderboardRowDTO(GROUP_MEMBER, "member_user", "Member", 42.5),
                        new LeaderboardRowDTO(GROUP_ADMIN, "admin_user", "Admin", 10.0)));

        List<LeaderboardEntryDTO> leaderboard = groupService.getLeaderboard(GROUP_ID, GROUP_ADMIN);

        assertEquals(2, leaderboard.size());
        assertEquals(1, leaderboard.get(0).position());
        assertEquals("member_user", leaderboard.get(0).username());
        assertEquals("Member", leaderboard.get(0).displayName());
        assertEquals(42.5, leaderboard.get(0).points());
        assertEquals(2, leaderboard.get(1).position());
        assertEquals("admin_user", leaderboard.get(1).username());
        assertEquals("Admin", leaderboard.get(1).displayName());
    }

    @Test
    void getLeaderboardIncludesUsernamesInEntries() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));
        when(groupMemberRepository.findLeaderboardByGroupId(GROUP_ID))
                .thenReturn(List.of(
                        new LeaderboardRowDTO(GROUP_ADMIN, "admin_user", "Admin", 20.0),
                        new LeaderboardRowDTO(GROUP_MEMBER, "member_user", "Member", 15.0)));

        List<LeaderboardEntryDTO> leaderboard = groupService.getLeaderboard(GROUP_ID, GROUP_MEMBER);

        assertEquals("admin_user", leaderboard.get(0).username());
        assertEquals("member_user", leaderboard.get(1).username());
    }

    @Test
    void getLeaderboardIncludesZeroPointMembers() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findLeaderboardByGroupId(GROUP_ID))
                .thenReturn(List.of(new LeaderboardRowDTO(GROUP_MEMBER, "member_user", "Member", 0.0)));

        List<LeaderboardEntryDTO> leaderboard = groupService.getLeaderboard(GROUP_ID, GROUP_ADMIN);

        assertEquals(1, leaderboard.size());
        assertEquals("member_user", leaderboard.getFirst().username());
        assertEquals(0.0, leaderboard.getFirst().points());
    }

    @Test
    void getLeaderboardOfMissingGroupFailsWithNotFound() {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(GroupNotFoundException.class, () -> groupService.getLeaderboard(MISSING_GROUP_ID, GROUP_ADMIN));

        verify(groupMemberRepository, never()).findLeaderboardByGroupId(any(Long.class));
    }

    @Test
    void nonMemberCannotGetLeaderboard() {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, OUTSIDER))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class, () -> groupService.getLeaderboard(GROUP_ID, OUTSIDER));

        verify(groupMemberRepository, never()).findLeaderboardByGroupId(any(Long.class));
    }

    /* ====== GROUP SEARCH TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "There must be a 'create group' option within the application"
     *
     * Test: Searching without a name filter lists every group where the user is a
     * member.
     */
    @Test
    void getGroupsWithoutFilterReturnsOnlyGroupsOfAuthenticatedUser() {
        var otherGroup = new Group("group_2", member);
        ReflectionTestUtils.setField(otherGroup, "id", 2L);
        when(groupMemberRepository.findByUserIdAndGroup_NameContainingIgnoreCaseAndActiveTrue(GROUP_MEMBER, ""))
                .thenReturn(List.of(new GroupMember(otherGroup, member, GroupRole.ADMIN)));

        List<GroupDTO> groups =
                groupService.getGroupsVisibleToUserAsDTO(new GroupSearchDTO(Optional.empty()), GROUP_MEMBER);

        assertEquals(1, groups.size());
        assertEquals("group_2", groups.get(0).name());
    }

    /**
     * S-46 | "There must be a 'create group' option within the application"
     *
     * Test: A group that does not exist is reported as absent rather than failing.
     */
    @Test
    void getGroupByIdReturnsEmptyWhenGroupDoesNotExist() throws Exception {
        when(groupRepository.findById(eq(MISSING_GROUP_ID))).thenReturn(Optional.empty());

        assertTrue(
                groupService.getGroupByIdForUser(MISSING_GROUP_ID, GROUP_ADMIN).isEmpty());
    }

    @Test
    void nonMemberCannotGetGroupById() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, OUTSIDER))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.getGroupByIdForUser(GROUP_ID, OUTSIDER));
    }

    /* ====== GROUP CATEGORY TESTS ====== */

    private GroupCategory aCategory(String name) {
        return group.addCategory(name);
    }

    @Test
    void getGroupCategoryFindsCategoryIgnoringCase() throws Exception {
        aCategory("Chores");
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        var category = groupService.getGroupCategoryForUser(GROUP_ID, "CHORES", GROUP_ADMIN);

        assertEquals("Chores", category.name());
    }

    @Test
    void getGroupCategoryOfMissingGroupFailsWithNotFound() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(MISSING_GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.empty());

        assertThrows(NoSuchEntityException.class, () -> groupService.getGroupCategory(MISSING_GROUP_ID, "Chores"));
    }

    @Test
    void getMissingGroupCategoryFailsWithNotFound() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        assertThrows(NoSuchEntityException.class, () -> groupService.getGroupCategory(GROUP_ID, "Chores"));
    }

    @Test
    void getGroupCategoriesReturnsAllCategoriesMapped() throws Exception {
        aCategory("Chores");
        aCategory("Shopping");
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        var categories = groupService.getGroupCategories(GROUP_ID);

        assertEquals(
                List.of("Chores", "Shopping"),
                categories.stream().map(GroupCategory::getName).toList());
    }

    @Test
    void getGroupCategoriesOfMissingGroupFailsWithNotFound() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(NoSuchEntityException.class, () -> groupService.getGroupCategories(MISSING_GROUP_ID));
    }

    @Test
    void createGroupCategoryAddsOptionalSettingsAndReturnsMappedCategory() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        CreateGroupCategoryDTO data =
                new CreateGroupCategoryDTO("Chores", Optional.of(3), Optional.of(Duration.ofHours(1)));

        var category = groupService.createGroupCategory(GROUP_ID, data);

        assertEquals("Chores", category.getName());
        assertEquals(1, group.getCategories().size());
        assertEquals(3, group.getCategories().getFirst().getMaxSubmissions().get());
        assertEquals(
                Duration.ofHours(1),
                group.getCategories().getFirst().getCooldown().get());
        verify(groupRepository).save(group);
    }

    @Test
    void createDuplicateGroupCategoryFailsWithoutSaving() {
        aCategory("Chores");
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        assertThrows(
                DuplicateEntityException.class,
                () -> groupService.createGroupCategory(
                        GROUP_ID, new CreateGroupCategoryDTO("CHORES", Optional.empty(), Optional.empty())));

        verify(groupRepository, never()).save(any(Group.class));
    }

    @Test
    void updateGroupCategoryChangesProvidedFields() throws Exception {
        GroupCategory category = aCategory("Chores");
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        ModifyGroupCategory data =
                new ModifyGroupCategory(Optional.of("Errands"), Optional.of(2), Optional.of(Duration.ofMinutes(30)));

        var resultingCategory = groupService.updateGroupCategory(GROUP_ID, "CHORES", data);

        assertEquals("Errands", resultingCategory.getName());
        assertEquals("Errands", resultingCategory.getName());
        assertEquals(2, resultingCategory.getMaxSubmissions().get());
        assertEquals(Duration.ofMinutes(30), resultingCategory.getCooldown().get());
        verify(groupRepository, never()).save(group);
    }

    @Test
    void updateGroupCategoryRejectsDuplicateNameWithoutChangingCategory() {
        GroupCategory original = aCategory("Chores");
        GroupMember adminMember = aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN);
        aCategory("Shopping");
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(eq(GROUP_ID), eq(GROUP_ADMIN)))
                .thenReturn(Optional.of(adminMember));

        assertThrows(
                DuplicateEntityException.class,
                () -> groupService.updateGroupCategoryAsDTO(
                        GROUP_ID,
                        "Chores",
                        new ModifyGroupCategory(Optional.of("SHOPPING"), Optional.empty(), Optional.empty()),
                        GROUP_ADMIN));

        assertEquals("Chores", original.getName());
        verify(groupRepository, never()).save(any(Group.class));
    }

    @Test
    void updateMissingGroupCategoryFailsWithNotFound() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        assertThrows(
                NoSuchEntityException.class,
                () -> groupService.updateGroupCategory(
                        GROUP_ID,
                        "Chores",
                        new ModifyGroupCategory(Optional.empty(), Optional.empty(), Optional.empty())));
    }

    /* ====== INVITATION TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "The system must send an invitation link by email to the selected user"
     *
     * Test: An administrator inviting an existing user that is not yet a member
     * triggers the invitation.
     */
    @Test
    void adminCanInviteUserOutsideTheGroup() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findById(INVITED_USER)).thenReturn(invitedUser);
        when(groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(GROUP_ID, INVITED_USER))
                .thenReturn(false);

        groupService.inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);

        verify(groupInvitationService).createInvite(any(GroupMember.class), eq(invitedUser));
    }

    /**
     * S-50 | "Only the group administrator can invite members"
     *
     * Test: A member without the ADMIN role cannot invite, and no invitation is created.
     */
    @Test
    void regularMemberCannotInvite() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.inviteMember(GROUP_ID, GROUP_MEMBER, INVITED_USER));

        verify(groupInvitationService, never()).createInvite(any(), any());
    }

    /**
     * S-50 | "Only the group administrator can invite members"
     *
     * Test: A user that does not belong to the group cannot invite anyone.
     */
    @Test
    void userOutsideTheGroupCannotInvite() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, OUTSIDER))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.inviteMember(GROUP_ID, OUTSIDER, INVITED_USER));

        verify(groupInvitationService, never()).createInvite(any(), any());
    }

    /**
     * S-50 | "The system must verify that the invited user exists"
     *
     * Test: Inviting an unknown username or email is rejected and creates no invitation.
     */
    @Test
    void invitingUnknownUserIsRejected() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findById(99L)).thenThrow(new UserNotFoundException("99"));

        assertThrows(UserNotFoundException.class, () -> groupService.inviteMember(GROUP_ID, GROUP_ADMIN, 99L));

        verify(groupInvitationService, never()).createInvite(any(), any());
    }

    /**
     * S-50 | "The system must verify that the invited user does not already
     * belong to the group"
     *
     * Test: Inviting somebody who is already a member is rejected as a conflict.
     */
    @Test
    void invitingExistingMemberIsRejected() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findById(INVITED_USER)).thenReturn(invitedUser);
        when(groupMemberRepository.existsByGroupIdAndUserIdAndActiveTrue(GROUP_ID, INVITED_USER))
                .thenReturn(true);

        ConflictException error = assertThrows(
                ConflictException.class, () -> groupService.inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER));

        assertEquals("The user already belongs to the group", error.getMessage());
        verify(groupInvitationService, never()).createInvite(any(), any());
    }

    /**
     * S-50 | "There must be an 'invite member' option within the group"
     *
     * Test: Inviting into a group that does not exist fails before any permission
     * check takes place.
     */
    @Test
    void invitingIntoMissingGroupFailsWithNotFound() throws Exception {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(
                GroupNotFoundException.class,
                () -> groupService.inviteMember(MISSING_GROUP_ID, GROUP_ADMIN, INVITED_USER));

        assertNotNull(groupInvitationService);
        verify(groupInvitationService, never()).createInvite(any(), any());
    }

    /* ====== MEMBER ROLE TESTS ====== */

    @Test
    void adminCanAssignReviewerRole() throws Exception {
        GroupMember member = aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER);
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(member));
        when(groupMemberRepository.save(member)).thenReturn(member);

        var result = groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.REVIEWER);

        assertEquals(GroupRole.REVIEWER, result.role());
        verify(groupMemberRepository).save(member);
    }

    @Test
    void adminCanDemoteReviewerToMember() throws Exception {
        GroupMember member = aMemberWithRole(GROUP_MEMBER, GroupRole.REVIEWER);
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(member));
        when(groupMemberRepository.save(member)).thenReturn(member);

        groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.MEMBER);

        assertEquals(GroupRole.MEMBER, member.getRole());
    }

    @Test
    void memberCannotChangeRoles() {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.changeMemberRole(GROUP_ID, GROUP_MEMBER, GROUP_ADMIN, GroupRole.MEMBER));

        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void reviewerCannotChangeRoles() {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.REVIEWER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.changeMemberRole(GROUP_ID, GROUP_MEMBER, GROUP_ADMIN, GroupRole.MEMBER));
    }

    @Test
    void changingRoleInMissingGroupFailsWithNotFound() {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(
                GroupNotFoundException.class,
                () -> groupService.changeMemberRole(MISSING_GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.MEMBER));
    }

    @Test
    void changingRoleOfNonMemberFailsWithNotFound() {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.empty());

        assertThrows(
                MemberNotFoundException.class,
                () -> groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.MEMBER));

        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void changingAdminRoleFailsWithConflict() {
        GroupMember adminMember = aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN);
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(adminMember));

        assertThrows(
                AdminRoleConflictException.class,
                () -> groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_ADMIN, GroupRole.MEMBER));

        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void assigningAdminRoleFailsWithConflict() {
        GroupMember member = aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER);
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(member));

        assertThrows(
                AdminRoleConflictException.class,
                () -> groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.ADMIN));

        verify(groupMemberRepository, never()).save(any(GroupMember.class));
        assertEquals(GroupRole.MEMBER, member.getRole());
    }

    @Test
    void requireMemberFailsWhenUserIsNotInGroup() {
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, OUTSIDER))
                .thenReturn(Optional.empty());

        assertThrows(InsufficientGroupPermissionsException.class, () -> groupService.requireMember(GROUP_ID, OUTSIDER));
    }

    @Test
    void requireAdminReturnsAdminMember() throws Exception {
        GroupMember adminMember = aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(adminMember));

        assertEquals(adminMember, groupService.requireAdmin(GROUP_ID, GROUP_ADMIN));
    }

    @Test
    void requireAdminRejectsNonAdmin() {
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class, () -> groupService.requireAdmin(GROUP_ID, GROUP_MEMBER));
    }

    @Test
    void requireReviewerReturnsReviewerMember() throws Exception {
        GroupMember reviewer = aMemberWithRole(GROUP_MEMBER, GroupRole.REVIEWER);
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(reviewer));

        assertEquals(reviewer, groupService.requireReviewer(GROUP_ID, GROUP_MEMBER));
    }

    @Test
    void requireReviewerRejectsMember() {
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.requireReviewer(GROUP_ID, GROUP_MEMBER));
    }

    /* ====== DEBT LIMIT TESTS - SCRUM-42 ====== */

    /**
     * S-42 | Test: A new group starts with a debt limit of 0.
     */
    @Test
    void newGroupHasZeroDebtLimit() {
        assertEquals(0, group.getDebtLimit());
    }

    /**
     * S-42 | "The group owner configures a cap"
     *
     * Test: The admin can change the group's debt limit.
     */
    @Test
    void adminCanChangeDebtLimit() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));

        groupService.changeDebtLimit(GROUP_ID, GROUP_ADMIN, 50);

        assertEquals(50, group.getDebtLimit());
    }

    /**
     * S-42 | Test: A regular member cannot change the debt limit, and it stays unchanged.
     */
    @Test
    void memberCannotChangeDebtLimit() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.changeDebtLimit(GROUP_ID, GROUP_MEMBER, 50));

        assertEquals(0, group.getDebtLimit());
    }

    /**
     * S-42 | Test: A reviewer cannot change the debt limit.
     */
    @Test
    void reviewerCannotChangeDebtLimit() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.REVIEWER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.changeDebtLimit(GROUP_ID, GROUP_MEMBER, 50));
    }

    /**
     * S-42 | Test: Changing the debt limit of a missing group fails with not found.
     */
    @Test
    void changingDebtLimitOfMissingGroupFailsWithNotFound() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(
                GroupNotFoundException.class, () -> groupService.changeDebtLimit(MISSING_GROUP_ID, GROUP_ADMIN, 50));
    }

    /* ====== POINTS VALIDITY TESTS - SCRUM-154 ====== */

    @Test
    void newGroupHasNoPointsValidity() {
        assertNull(group.getPointsValidityDays());
    }

    @Test
    void adminCanChangePointsValidity() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));

        groupService.changePointsValidity(GROUP_ID, GROUP_ADMIN, 30);

        assertEquals(30, group.getPointsValidityDays());
    }

    @Test
    void adminCanRemovePointsValidity() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));

        groupService.changePointsValidity(GROUP_ID, GROUP_ADMIN, 30);
        groupService.changePointsValidity(GROUP_ID, GROUP_ADMIN, null);

        assertNull(group.getPointsValidityDays());
    }

    @Test
    void memberCannotChangePointsValidity() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> groupService.changePointsValidity(GROUP_ID, GROUP_MEMBER, 30));

        assertNull(group.getPointsValidityDays());
    }

    @Test
    void changingPointsValidityOfMissingGroupFailsWithNotFound() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(
                GroupNotFoundException.class,
                () -> groupService.changePointsValidity(MISSING_GROUP_ID, GROUP_ADMIN, 30));
    }

    @Test
    void groupRejectsNonPositivePointsValidity() {
        assertThrows(IllegalArgumentException.class, () -> group.changePointsValidity(0));
        assertThrows(IllegalArgumentException.class, () -> group.changePointsValidity(-1));
        assertNull(group.getPointsValidityDays());
    }
}
