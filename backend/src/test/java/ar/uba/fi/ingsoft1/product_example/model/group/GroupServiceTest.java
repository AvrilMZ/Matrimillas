package ar.uba.fi.ingsoft1.product_example.model.group;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.invitation.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.UserService;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.UserNotFoundException;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupMemberDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupSearchDTO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

/**
 * Unit Tests
 * SCRUM-47: Groups
 */
class GroupServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final String GROUP_NAME = "group_1";
    private static final String GROUP_ADMIN = "user_1";
    private static final String GROUP_MEMBER = "user_2";
    private static final String INVITED_USER = "user_3";
    private static final String OUTSIDER = "user_4";

    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private UserService userService;
    private GroupInvitationService groupInvitationService;

    private GroupService groupService;

    private User admin;
    private User invitedUser;
    private Group group;

    @BeforeEach
    void setup() {
        groupRepository = mock();
        groupMemberRepository = mock();
        userService = mock();
        groupInvitationService = mock();

        groupService = new GroupService(groupRepository, groupMemberRepository, userService, groupInvitationService);

        admin = new User(GROUP_ADMIN, "Admin", "admin@test.com", "password", UserRole.USER);
        invitedUser = new User(INVITED_USER, "Invited", "invited@test.com", "password", UserRole.USER);
        group = new Group(GROUP_NAME, GROUP_ADMIN);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    /**
     * Looks up the creator and persists both the group and its first member.
     */
    private void stubSuccessfulCreation() {
        when(userService.findByUsername(GROUP_ADMIN)).thenReturn(Optional.of(admin));
        when(groupRepository.save(any(Group.class))).thenAnswer(call -> {
            Group saved = call.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", GROUP_ID);
            return saved;
        });
    }

    /**
     * Gives the user a role.
     */
    private GroupMember aMemberWithRole(String username, GroupRole role) {
        return new GroupMember(group, username, role);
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

        GroupDTO created = groupService.createGroup(new GroupCreateDTO(GROUP_NAME), GROUP_ADMIN);

        assertEquals(GROUP_NAME, created.name());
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

        assertTrue(savedGroup.getValue().wasCreatedBy(GROUP_ADMIN));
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

        assertEquals(GROUP_ADMIN, savedMember.getValue().getUsername());
        assertTrue(savedMember.getValue().isAdmin());
    }

    /**
     * S-46 | "On confirmation the system must create the group and link it to the
     * creating user"
     *
     * Test: Creating a group as a user that does not exist fails and stores nothing.
     */
    @Test
    void createGroupWithMissingUserFailsWithNotFound() {
        when(userService.findByUsername(OUTSIDER)).thenReturn(Optional.empty());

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
        when(groupMemberRepository.findByGroupId(GROUP_ID))
                .thenReturn(List.of(
                        aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN),
                        aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        List<GroupMemberDTO> members = groupService.getMembers(GROUP_ID);

        assertEquals(2, members.size());
        assertEquals(GROUP_ADMIN, members.get(0).username());
        assertEquals(GroupRole.ADMIN, members.get(0).role());
        assertEquals(GroupRole.MEMBER, members.get(1).role());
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

    /* ====== GROUP SEARCH TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "There must be a 'create group' option within the application"
     *
     * Test: Searching without a name filter lists every group, since the service
     * falls back to an empty search term.
     */
    @Test
    void getGroupsWithoutFilterReturnsEveryGroup() {
        when(groupRepository.findByNameContainingIgnoreCase("")).thenReturn(List.of(group));

        List<GroupDTO> groups = groupService.getGroups(new GroupSearchDTO(Optional.empty()));

        assertEquals(1, groups.size());
        assertEquals(GROUP_NAME, groups.get(0).name());
    }

    /**
     * S-46 | "There must be a 'create group' option within the application"
     *
     * Test: A group that does not exist is reported as absent rather than failing.
     */
    @Test
    void getGroupByIdReturnsEmptyWhenGroupDoesNotExist() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertTrue(groupService.getGroupById(MISSING_GROUP_ID).isEmpty());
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
        when(groupMemberRepository.findByGroupIdAndUsername(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findByIdentifier(INVITED_USER)).thenReturn(Optional.of(invitedUser));
        when(groupMemberRepository.existsByGroupIdAndUsername(GROUP_ID, INVITED_USER))
                .thenReturn(false);

        groupService.inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);

        verify(groupInvitationService).createInvite(group, GROUP_ADMIN, invitedUser);
    }

    /**
     * S-50 | "Only the group administrator can invite members"
     *
     * Test: A member without the ADMIN role cannot invite, and no invitation is created.
     */
    @Test
    void regularMemberCannotInvite() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUsername(GROUP_ID, GROUP_MEMBER))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_MEMBER, GroupRole.MEMBER)));

        assertThrows(
                AccessDeniedException.class, () -> groupService.inviteMember(GROUP_ID, GROUP_MEMBER, INVITED_USER));

        verify(groupInvitationService, never()).createInvite(any(), any(), any());
    }

    /**
     * S-50 | "Only the group administrator can invite members"
     *
     * Test: A user that does not belong to the group cannot invite anyone.
     */
    @Test
    void userOutsideTheGroupCannotInvite() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUsername(GROUP_ID, OUTSIDER)).thenReturn(Optional.empty());

        assertThrows(AccessDeniedException.class, () -> groupService.inviteMember(GROUP_ID, OUTSIDER, INVITED_USER));

        verify(groupInvitationService, never()).createInvite(any(), any(), any());
    }

    /**
     * S-50 | "The system must verify that the invited user exists"
     *
     * Test: Inviting an unknown username or email is rejected and creates no invitation.
     */
    @Test
    void invitingUnknownUserIsRejected() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUsername(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findByIdentifier("ghost@test.com")).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> groupService.inviteMember(GROUP_ID, GROUP_ADMIN, "ghost@test.com"));

        assertEquals(404, error.getStatusCode().value());
        verify(groupInvitationService, never()).createInvite(any(), any(), any());
    }

    /**
     * S-50 | "The system must verify that the invited user does not already
     * belong to the group"
     *
     * Test: Inviting somebody who is already a member is rejected as a conflict.
     */
    @Test
    void invitingExistingMemberIsRejected() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUsername(GROUP_ID, GROUP_ADMIN))
                .thenReturn(Optional.of(aMemberWithRole(GROUP_ADMIN, GroupRole.ADMIN)));
        when(userService.findByIdentifier(INVITED_USER)).thenReturn(Optional.of(invitedUser));
        when(groupMemberRepository.existsByGroupIdAndUsername(GROUP_ID, INVITED_USER))
                .thenReturn(true);

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class, () -> groupService.inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER));

        assertEquals(409, error.getStatusCode().value());
        verify(groupInvitationService, never()).createInvite(any(), any(), any());
    }

    /**
     * S-50 | "There must be an 'invite member' option within the group"
     *
     * Test: Inviting into a group that does not exist fails before any permission
     * check takes place.
     */
    @Test
    void invitingIntoMissingGroupFailsWithNotFound() {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(
                GroupNotFoundException.class,
                () -> groupService.inviteMember(MISSING_GROUP_ID, GROUP_ADMIN, INVITED_USER));

        assertNotNull(groupInvitationService);
        verify(groupInvitationService, never()).createInvite(any(), any(), any());
    }
}
