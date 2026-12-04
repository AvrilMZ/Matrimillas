package ar.uba.fi.ingsoft1.product_example.controllers;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.config.security.JwtService;
import ar.uba.fi.ingsoft1.product_example.config.security.SecurityConfig;
import ar.uba.fi.ingsoft1.product_example.model.group.*;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupLeavePreviewDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupMemberDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.group.LeaderboardEntryDTO;
import ar.uba.fi.ingsoft1.product_example.services.GroupInvitationService;
import ar.uba.fi.ingsoft1.product_example.services.GroupKickService;
import ar.uba.fi.ingsoft1.product_example.services.GroupLeaveService;
import ar.uba.fi.ingsoft1.product_example.services.GroupService;
import ar.uba.fi.ingsoft1.product_example.services.TaskService;
import ar.uba.fi.ingsoft1.product_example.services.UserService;
import ar.uba.fi.ingsoft1.product_example.services.repositories.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Web Layer Tests
 * SCRUM-47: Groups
 *
 * The GroupService is mocked; only the HTTP contract is verified.
 * - routing, status codes, request validation, error mapping and authentication.
 */
@WebMvcTest(controllers = GroupRestController.class)
@Import({SecurityConfig.class, JwtService.class})
class GroupRestControllerTest {

    private static final Long GROUP_ID = 1L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final String GROUP_NAME = "group_1";
    private static final String GROUP_ADMIN_USERNAME = "user_1";
    private static final String GROUP_MEMBER_USERNAME = "user_2";
    private static final String INVITED_USER_USERNAME = "user_3";
    private static final String OUTSIDER_USERNAME = "user_4";
    private static final Long GROUP_ADMIN = 1L;
    private static final Long GROUP_MEMBER = 2L;
    private static final Long INVITED_USER = 3L;
    private static final Long OUTSIDER = 4L;

    private static final String GROUPS_URL = "/groups";
    private static final String GROUP_URL = "/groups/1";
    private static final String MEMBERS_URL = "/groups/1/members";
    private static final String LEADERBOARD_URL = "/groups/1/leaderboard";
    private static final String INVITATIONS_URL = "/groups/1/invitations";
    private static final String MEMBER_ROLE_URL = "/groups/1/members/" + GROUP_MEMBER_USERNAME;
    private static final String DEBT_LIMIT_URL = "/groups/1/debt-limit";
    private static final String POINTS_VALIDITY_URL = "/groups/1/points-validity";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GroupService groupService;

    @MockitoBean
    private GroupLeaveService groupLeaveService;

    @MockitoBean
    private GroupKickService groupKickService;

    @MockitoBean
    private GroupInvitationService groupInvitationService;

    @MockitoBean
    private TaskService taskService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private UserRepository userRepository;

    @BeforeEach
    void resolveAuthenticatedUsers() throws Exception {
        TestAuthentication.installJwtPrincipal();
        when(userRepository.existsById(anyLong())).thenReturn(true);
        when(userService.getUserIdByUsername(any()))
                .thenAnswer(invocation -> switch (invocation.getArgument(0, String.class)) {
                    case GROUP_ADMIN_USERNAME -> GROUP_ADMIN;
                    case GROUP_MEMBER_USERNAME -> GROUP_MEMBER;
                    case INVITED_USER_USERNAME -> INVITED_USER;
                    case OUTSIDER_USERNAME -> OUTSIDER;
                    default -> 99L;
                });
        when(userService.getUserIdByIdentifier(any())).thenReturn(INVITED_USER);
    }

    /**
     * Builds the DTO the service would return.
     */
    private GroupDTO createGroupDTO() {
        return new GroupDTO(GROUP_ID, GROUP_NAME, 0, null);
    }

    /**
     * Builds a POST request with the given JSON body.
     */
    private MockHttpServletRequestBuilder postRequest(String url, String body) {
        return post(url).content(body).contentType(MediaType.APPLICATION_JSON);
    }

    private MockHttpServletRequestBuilder patchRoleRequest(String body) {
        return patch(MEMBER_ROLE_URL).content(body).contentType(MediaType.APPLICATION_JSON);
    }

    private MockHttpServletRequestBuilder patchDebtLimitRequest(String body) {
        return patch(DEBT_LIMIT_URL).content(body).contentType(MediaType.APPLICATION_JSON);
    }

    private MockHttpServletRequestBuilder patchPointsValidityRequest(String body) {
        return patch(POINTS_VALIDITY_URL).content(body).contentType(MediaType.APPLICATION_JSON);
    }

    /* ====== GROUP CREATION TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "On confirmation the system must create the group and link it to the
     * creating user"
     *
     * Test: A valid request returns 201 Created with the group in the body, and the
     * group's owner is the authenticated user.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createGroupReturnsCreated() throws Exception {
        when(groupService.createGroupAsGroupDTO(any(), eq(GROUP_ADMIN))).thenReturn(createGroupDTO());

        MockHttpServletRequestBuilder request = postRequest(GROUPS_URL, "{\"name\":\"Group 1\"}");

        mockMvc.perform(request)
                .andExpectAll(
                        status().isCreated(),
                        jsonPath("$.id").value(GROUP_ID),
                        jsonPath("$.name").value(GROUP_NAME));
    }

    /**
     * S-46 | "The system must validate that the group name is mandatory"
     *
     * Test: A blank name is rejected with 400 and the service is never reached.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createGroupWithBlankNameReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = postRequest(GROUPS_URL, "{\"name\":\"   \"}");

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(groupService, never()).createGroupAsGroupDTO(any(), any());
    }

    /**
     * S-46 | "The system must validate that the group name is mandatory"
     *
     * Test: A request without the name field is rejected with 400.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void createGroupWithoutNameReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = postRequest(GROUPS_URL, "{}");

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(groupService, never()).createGroupAsGroupDTO(any(), any());
    }

    /**
     * S-46 | "On confirmation the system must create the group and link it to the
     * creating user"
     *
     * Test: The creator is taken from the authentication, not from the request body.
     */
    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void createGroupUsesAuthenticatedUserAsCreator() throws Exception {
        when(groupService.createGroupAsGroupDTO(any(), eq(GROUP_MEMBER)))
                .thenReturn(new GroupDTO(GROUP_ID, GROUP_NAME, 0, null));

        MockHttpServletRequestBuilder request = postRequest(GROUPS_URL, "{\"name\":\"Group 1\"}");

        mockMvc.perform(request).andExpect(status().isCreated());

        verify(groupService).createGroupAsGroupDTO(any(), eq(GROUP_MEMBER));
    }

    /* ====== GROUP QUERY TESTS - SCRUM-46 ====== */

    /**
     * S-46 | No acceptance criterion.
     *
     * Test: The group list is returned as a JSON array with 200 OK.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getGroupsReturnsOk() throws Exception {
        when(groupService.getGroupsVisibleToUserAsDTO(any(), eq(GROUP_ADMIN))).thenReturn(List.of(createGroupDTO()));

        mockMvc.perform(get(GROUPS_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(1),
                        jsonPath("$[0].name").value(GROUP_NAME));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getGroupsPassesNameQueryParameterToService() throws Exception {
        when(groupService.getGroupsVisibleToUserAsDTO(any(), eq(GROUP_ADMIN))).thenReturn(List.of(createGroupDTO()));

        mockMvc.perform(get(GROUPS_URL).queryParam("name", GROUP_NAME)).andExpect(status().isOk());

        verify(groupService)
                .getGroupsVisibleToUserAsDTO(
                        argThat(filter -> filter.name().equals(Optional.of(GROUP_NAME))), eq(GROUP_ADMIN));
    }

    /**
     * S-46 | No acceptance criterion.
     *
     * Test: An existing group is returned with 200 OK.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getGroupByIdReturnsOk() throws Exception {
        when(groupService.getGroupByIdForUser(eq(GROUP_ID), any())).thenReturn(Optional.of(createGroupDTO()));

        mockMvc.perform(get(GROUP_URL))
                .andExpectAll(status().isOk(), jsonPath("$.name").value(GROUP_NAME));
    }

    /**
     * S-46 | No acceptance criterion.
     *
     * Test: Asking for a group that does not exist answers 404 and not an empty body.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getMissingGroupByIdReturnsNotFound() throws Exception {
        when(groupService.getGroupByIdForUser(eq(MISSING_GROUP_ID), any())).thenReturn(Optional.empty());

        mockMvc.perform(get("/groups/99")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void getGroupByIdForNonMemberReturnsForbidden() throws Exception {
        when(groupService.getGroupByIdForUser(GROUP_ID, OUTSIDER))
                .thenThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"));

        mockMvc.perform(get(GROUP_URL)).andExpect(status().isForbidden());
    }

    /* ====== MEMBER LISTING TESTS - SCRUM-46 ====== */

    /**
     * S-46 | "The creating user must be registered as administrator/host of the group"
     *
     * Test: The member list exposes each member's username and role with 200 OK.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getMembersReturnsOk() throws Exception {
        when(groupService.getMembersAsGroupMemberDTO(eq(GROUP_ID), any()))
                .thenReturn(List.of(
                        new GroupMemberDTO(GROUP_ADMIN_USERNAME, GroupRole.ADMIN, false, 0),
                        new GroupMemberDTO(GROUP_MEMBER_USERNAME, GroupRole.MEMBER, false, 0)));

        mockMvc.perform(get(MEMBERS_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].username").value(GROUP_ADMIN_USERNAME),
                        jsonPath("$[0].role").value("ADMIN"));
    }

    /**
     * S-46 | "The creating user must be registered as administrator/host of the group"
     *
     * Test: Listing the members of a group that does not exist is mapped to 404.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getMembersOfMissingGroupReturnsNotFound() throws Exception {
        when(groupService.getMembersAsGroupMemberDTO(eq(GROUP_ID), any()))
                .thenThrow(new GroupNotFoundException(GROUP_ID));

        mockMvc.perform(get(MEMBERS_URL)).andExpect(status().isNotFound());
    }

    /* ====== LEADERBOARD TESTS ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getLeaderboardReturnsOk() throws Exception {
        when(groupService.getLeaderboard(GROUP_ID, GROUP_ADMIN))
                .thenReturn(List.of(
                        new LeaderboardEntryDTO(1, "member_user", "Member", 42.5),
                        new LeaderboardEntryDTO(2, "admin_user", "Admin", 10.0)));

        mockMvc.perform(get(LEADERBOARD_URL))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.length()").value(2),
                        jsonPath("$[0].position").value(1),
                        jsonPath("$[0].username").value("member_user"),
                        jsonPath("$[0].displayName").value("Member"),
                        jsonPath("$[0].points").value(42.5));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void getLeaderboardUsesAuthenticatedUserAsRequester() throws Exception {
        when(groupService.getLeaderboard(GROUP_ID, GROUP_MEMBER))
                .thenReturn(List.of(new LeaderboardEntryDTO(1, "member_user", "Member", 12.0)));

        mockMvc.perform(get(LEADERBOARD_URL)).andExpect(status().isOk());

        verify(groupService).getLeaderboard(GROUP_ID, GROUP_MEMBER);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getLeaderboardCanReturnEmptyList() throws Exception {
        when(groupService.getLeaderboard(GROUP_ID, GROUP_ADMIN)).thenReturn(List.of());

        mockMvc.perform(get(LEADERBOARD_URL))
                .andExpectAll(status().isOk(), jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void getLeaderboardOfMissingGroupReturnsNotFound() throws Exception {
        when(groupService.getLeaderboard(GROUP_ID, GROUP_ADMIN)).thenThrow(new GroupNotFoundException(GROUP_ID));

        mockMvc.perform(get(LEADERBOARD_URL)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void getLeaderboardForNonMemberReturnsForbidden() throws Exception {
        String message = "The user doesn't belong to the group";
        when(groupService.getLeaderboard(GROUP_ID, OUTSIDER))
                .thenThrow(new InsufficientGroupPermissionsException(message));

        mockMvc.perform(get(LEADERBOARD_URL))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    /* ====== INVITATION TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "The system must send an invitation link by email to the selected user"
     *
     * Test: A valid invitation returns 202 Accepted and is issued on behalf of the
     * authenticated user.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void inviteMemberReturnsAccepted() throws Exception {
        MockHttpServletRequestBuilder request =
                postRequest(INVITATIONS_URL, "{\"recipientName\":\"" + INVITED_USER_USERNAME + "\"}");

        mockMvc.perform(request).andExpect(status().isAccepted());

        verify(groupService).inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);
    }

    /**
     * S-50 | "The administrator must be able to enter the username or email of the
     * relative they want to invite"
     *
     * Test: An empty recipientName is rejected with 400 and no invitation is attempted.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void inviteMemberWithEmptyIdentifierReturnsBadRequest() throws Exception {
        MockHttpServletRequestBuilder request = postRequest(INVITATIONS_URL, "{\"recipientName\":\"  \"}");

        mockMvc.perform(request).andExpect(status().isBadRequest());

        verify(groupService, never()).inviteMember(any(Long.class), any(), any());
    }

    /**
     * S-50 | "Only the group administrator can invite members"
     *
     * Test: A member without the ADMIN role gets 403 Forbidden.
     */
    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void inviteMemberWithoutPermissionReturnsForbidden() throws Exception {
        doThrow(new InsufficientGroupPermissionsException("Only a group administrator can invite members"))
                .when(groupService)
                .inviteMember(GROUP_ID, GROUP_MEMBER, INVITED_USER);

        MockHttpServletRequestBuilder request =
                postRequest(INVITATIONS_URL, "{\"recipientName\":\"" + INVITED_USER_USERNAME + "\"}");

        mockMvc.perform(request)
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$.detail").value("Only a group administrator can invite members"));
    }

    /**
     * S-50 | "There must be an 'invite member' option in the group"
     *
     * Test: Inviting into a group that does not exist is mapped to 404.
     */
    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void inviteIntoMissingGroupReturnsNotFound() throws Exception {
        doThrow(new GroupNotFoundException(GROUP_ID))
                .when(groupService)
                .inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);

        MockHttpServletRequestBuilder request =
                postRequest(INVITATIONS_URL, "{\"recipientName\":\"" + INVITED_USER_USERNAME + "\"}");

        mockMvc.perform(request).andExpect(status().isNotFound());
    }

    /**
     * S-50 | "The invited user, when opening the link, must see a popup with the
     * group name and the option to accept"
     *
     * Test: Reading the invitation details is public, since the invited user follows
     * the emailed link before logging in.
     */
    @Test
    void getInvitationDetailsIsPublic() throws Exception {
        mockMvc.perform(get("/groups/invitations/some-token")).andExpect(status().isOk());

        verify(groupInvitationService).getInvitationDetails("some-token");
    }

    /* ====== INVITATION ERROR MAPPING TESTS - SCRUM-67 ====== */

    private static final String INVITATION_TOKEN = "some-token";
    private static final String INVITATION_DETAILS_URL = "/groups/invitations/" + INVITATION_TOKEN;
    private static final String ACCEPT_INVITATION_URL = INVITATION_DETAILS_URL + "/accept";

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void inviteExistingMemberReturnsConflict() throws Exception {
        doThrow(new ConflictException("The user already belongs to the group"))
                .when(groupService)
                .inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);

        mockMvc.perform(postRequest(INVITATIONS_URL, "{\"recipientName\":\"" + INVITED_USER_USERNAME + "\"}"))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("The user already belongs to the group"));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void inviteUserWithPendingInvitationReturnsConflict() throws Exception {
        doThrow(new ConflictException("There is already an active invitation for the user"))
                .when(groupService)
                .inviteMember(GROUP_ID, GROUP_ADMIN, INVITED_USER);

        mockMvc.perform(postRequest(INVITATIONS_URL, "{\"recipientName\":\"" + INVITED_USER_USERNAME + "\"}"))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("There is already an active invitation for the user"));
    }

    @Test
    void getUnknownInvitationDetailsReturnsNotFound() throws Exception {
        when(groupInvitationService.getInvitationDetails(INVITATION_TOKEN))
                .thenThrow(new NoSuchEntityException("hash", "Invitation not found"));

        mockMvc.perform(get(INVITATION_DETAILS_URL))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Invitation not found"));
    }

    @Test
    void getExpiredInvitationDetailsReturnsGone() throws Exception {
        when(groupInvitationService.getInvitationDetails(INVITATION_TOKEN))
                .thenThrow(new InvitationNoLongerValidException());

        mockMvc.perform(get(INVITATION_DETAILS_URL))
                .andExpectAll(
                        status().isGone(),
                        jsonPath("$.status").value(410),
                        jsonPath("$.detail").value("The invitation has expired or has already been accepted"));
    }

    @Test
    @WithMockUser(username = INVITED_USER_USERNAME)
    void acceptUnknownInvitationReturnsNotFound() throws Exception {
        doThrow(new NoSuchEntityException("hash", "Invitation not found"))
                .when(groupInvitationService)
                .acceptInvitation(INVITATION_TOKEN, INVITED_USER);

        mockMvc.perform(post(ACCEPT_INVITATION_URL))
                .andExpectAll(
                        status().isNotFound(),
                        jsonPath("$.status").value(404),
                        jsonPath("$.detail").value("Invitation not found"));
    }

    @Test
    @WithMockUser(username = INVITED_USER_USERNAME)
    void acceptInvitationForAnotherUserReturnsForbidden() throws Exception {
        doThrow(new MissingPermissionsException("The invitation does not correspond to the authenticated user"))
                .when(groupInvitationService)
                .acceptInvitation(INVITATION_TOKEN, INVITED_USER);

        mockMvc.perform(post(ACCEPT_INVITATION_URL))
                .andExpectAll(
                        status().isForbidden(),
                        jsonPath("$.status").value(403),
                        jsonPath("$.detail").value("The invitation does not correspond to the authenticated user"));
    }

    @Test
    @WithMockUser(username = INVITED_USER_USERNAME)
    void acceptInvitationWhenAlreadyAMemberReturnsConflict() throws Exception {
        doThrow(new ConflictException("The user already belongs to the group"))
                .when(groupInvitationService)
                .acceptInvitation(INVITATION_TOKEN, INVITED_USER);

        mockMvc.perform(post(ACCEPT_INVITATION_URL))
                .andExpectAll(
                        status().isConflict(),
                        jsonPath("$.status").value(409),
                        jsonPath("$.detail").value("The user already belongs to the group"));
    }

    @Test
    @WithMockUser(username = INVITED_USER_USERNAME)
    void acceptExpiredInvitationReturnsGone() throws Exception {
        doThrow(new InvitationNoLongerValidException())
                .when(groupInvitationService)
                .acceptInvitation(INVITATION_TOKEN, INVITED_USER);

        mockMvc.perform(post(ACCEPT_INVITATION_URL))
                .andExpectAll(
                        status().isGone(),
                        jsonPath("$.status").value(410),
                        jsonPath("$.detail").value("The invitation has expired or has already been accepted"));
    }

    /* ====== MEMBER ROLE TESTS ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleReturnsUpdatedMember() throws Exception {
        when(groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.REVIEWER))
                .thenReturn(new GroupMemberDTO(GROUP_MEMBER_USERNAME, GroupRole.REVIEWER, false, 0));

        mockMvc.perform(patchRoleRequest("{\"role\":\"REVIEWER\"}"))
                .andExpectAll(
                        status().isOk(),
                        jsonPath("$.username").value(GROUP_MEMBER_USERNAME),
                        jsonPath("$.role").value("REVIEWER"));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void updateMemberRoleWithoutPermissionReturnsForbiddenWithDetail() throws Exception {
        String message = "Insufficient Permissions: Only the admin of the group can do this action";
        when(groupService.changeMemberRole(GROUP_ID, GROUP_MEMBER, GROUP_ADMIN, GroupRole.MEMBER))
                .thenThrow(new MissingPermissionsException(message));

        mockMvc.perform(patch("/groups/1/members/" + GROUP_ADMIN_USERNAME)
                        .content("{\"role\":\"MEMBER\"}")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleWithInvalidRoleReturnsBadRequest() throws Exception {
        mockMvc.perform(patchRoleRequest("{\"role\":\"BOSS\"}")).andExpect(status().isBadRequest());

        verify(groupService, never()).changeMemberRole(any(Long.class), any(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleWithEmptyBodyReturnsBadRequest() throws Exception {
        mockMvc.perform(patchRoleRequest("")).andExpect(status().isBadRequest());

        verify(groupService, never()).changeMemberRole(any(Long.class), any(), any(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleForMissingGroupReturnsNotFound() throws Exception {
        when(groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.MEMBER))
                .thenThrow(new GroupNotFoundException(GROUP_ID));

        mockMvc.perform(patchRoleRequest("{\"role\":\"MEMBER\"}")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleForMissingMemberReturnsNotFound() throws Exception {
        when(groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.MEMBER))
                .thenThrow(new MemberNotFoundException(GROUP_ID, GROUP_MEMBER_USERNAME));

        mockMvc.perform(patchRoleRequest("{\"role\":\"MEMBER\"}")).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateMemberRoleWithAdminConflictReturnsConflict() throws Exception {
        when(groupService.changeMemberRole(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER, GroupRole.ADMIN))
                .thenThrow(new AdminRoleConflictException("The ADMIN role cannot be assigned to another member"));

        mockMvc.perform(patchRoleRequest("{\"role\":\"ADMIN\"}")).andExpect(status().isConflict());
    }

    /* ====== DEBT LIMIT TESTS - SCRUM-42 ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateDebtLimitReturnsNoContent() throws Exception {
        mockMvc.perform(patchDebtLimitRequest("{\"debtLimit\":50}")).andExpect(status().isNoContent());

        verify(groupService).changeDebtLimit(GROUP_ID, GROUP_ADMIN, 50);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateDebtLimitWithNegativeValueReturnsBadRequest() throws Exception {
        mockMvc.perform(patchDebtLimitRequest("{\"debtLimit\":-1}")).andExpect(status().isBadRequest());

        verify(groupService, never()).changeDebtLimit(any(Long.class), any(Long.class), any(Integer.class));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateDebtLimitWithoutValueReturnsBadRequest() throws Exception {
        mockMvc.perform(patchDebtLimitRequest("{}")).andExpect(status().isBadRequest());

        verify(groupService, never()).changeDebtLimit(any(Long.class), any(Long.class), any(Integer.class));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void updateDebtLimitWithoutPermissionReturnsForbidden() throws Exception {
        String message = "Insufficient Permissions: Only the admin of the group can do this action";
        doThrow(new MissingPermissionsException(message))
                .when(groupService)
                .changeDebtLimit(GROUP_ID, GROUP_MEMBER, 50);

        mockMvc.perform(patchDebtLimitRequest("{\"debtLimit\":50}"))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updateDebtLimitForMissingGroupReturnsNotFound() throws Exception {
        doThrow(new GroupNotFoundException(GROUP_ID)).when(groupService).changeDebtLimit(GROUP_ID, GROUP_ADMIN, 50);

        mockMvc.perform(patchDebtLimitRequest("{\"debtLimit\":50}")).andExpect(status().isNotFound());
    }

    /* ====== POINTS VALIDITY TESTS - SCRUM-154 ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updatePointsValidityReturnsNoContent() throws Exception {
        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":30}"))
                .andExpect(status().isNoContent());

        verify(groupService).changePointsValidity(GROUP_ID, GROUP_ADMIN, 30);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updatePointsValidityWithNullRemovesValidity() throws Exception {
        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":null}"))
                .andExpect(status().isNoContent());

        verify(groupService).changePointsValidity(GROUP_ID, GROUP_ADMIN, null);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updatePointsValidityWithZeroReturnsBadRequest() throws Exception {
        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":0}"))
                .andExpect(status().isBadRequest());

        verify(groupService, never()).changePointsValidity(anyLong(), anyLong(), any());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updatePointsValidityWithNegativeValueReturnsBadRequest() throws Exception {
        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":-5}"))
                .andExpect(status().isBadRequest());

        verify(groupService, never()).changePointsValidity(anyLong(), anyLong(), any());
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void updatePointsValidityWithoutPermissionReturnsForbidden() throws Exception {
        String message = "Insufficient Permissions: Only the admin of the group can do this action";
        doThrow(new MissingPermissionsException(message))
                .when(groupService)
                .changePointsValidity(GROUP_ID, GROUP_MEMBER, 30);

        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":30}"))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void updatePointsValidityForMissingGroupReturnsNotFound() throws Exception {
        doThrow(new GroupNotFoundException(GROUP_ID))
                .when(groupService)
                .changePointsValidity(GROUP_ID, GROUP_ADMIN, 30);

        mockMvc.perform(patchPointsValidityRequest("{\"pointsValidityDays\":30}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void groupDtoExposesPointsValidityDays() throws Exception {
        when(groupService.createGroupAsGroupDTO(any(), eq(GROUP_ADMIN)))
                .thenReturn(new GroupDTO(GROUP_ID, GROUP_NAME, 0, 30));

        mockMvc.perform(postRequest(GROUPS_URL, "{\"name\":\"Group 1\"}"))
                .andExpectAll(
                        status().isCreated(), jsonPath("$.pointsValidityDays").value(30));
    }

    /* ====== LEAVE GROUP TESTS - SCRUM-137 ====== */

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void leaveGroupReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/groups/1/members/me")).andExpect(status().isNoContent());

        verify(groupLeaveService).leaveGroup(GROUP_ID, GROUP_MEMBER, null);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void leaveGroupPassesSelectedNewOwner() throws Exception {
        mockMvc.perform(delete("/groups/1/members/me").queryParam("newOwnerUsername", GROUP_MEMBER_USERNAME))
                .andExpect(status().isNoContent());

        verify(groupLeaveService).leaveGroup(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER_USERNAME);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void leaveGroupWithConflictReturnsConflict() throws Exception {
        String message = "You are the only member of this group and cannot leave it";
        doThrow(new CannotLeaveGroupException(message)).when(groupLeaveService).leaveGroup(GROUP_ID, GROUP_ADMIN, null);

        mockMvc.perform(delete("/groups/1/members/me"))
                .andExpectAll(status().isConflict(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void leaveGroupForNonMemberReturnsForbidden() throws Exception {
        String message = "The user doesn't belong to the group";
        doThrow(new InsufficientGroupPermissionsException(message))
                .when(groupLeaveService)
                .leaveGroup(GROUP_ID, OUTSIDER, null);

        mockMvc.perform(delete("/groups/1/members/me"))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void getLeavePreviewReturnsGroupBalance() throws Exception {
        when(groupLeaveService.getLeavePreview(GROUP_ID, GROUP_MEMBER)).thenReturn(new GroupLeavePreviewDTO(30.0));

        mockMvc.perform(get("/groups/1/leave-preview"))
                .andExpectAll(status().isOk(), jsonPath("$.groupBalance").value(30.0));
    }

    @Test
    @WithMockUser(username = OUTSIDER_USERNAME)
    void getLeavePreviewForNonMemberReturnsForbidden() throws Exception {
        String message = "The user doesn't belong to the group";
        doThrow(new InsufficientGroupPermissionsException(message))
                .when(groupLeaveService)
                .getLeavePreview(GROUP_ID, OUTSIDER);

        mockMvc.perform(get("/groups/1/leave-preview"))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    /* ====== KICK MEMBER TESTS - SCRUM-137 ====== */

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void kickMemberReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/groups/1/members/{username}", GROUP_MEMBER_USERNAME))
                .andExpect(status().isNoContent());

        verify(groupKickService).kickMember(GROUP_ID, GROUP_ADMIN, GROUP_MEMBER_USERNAME);
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void kickMemberSelfReturnsConflict() throws Exception {
        String message = "You cannot kick yourself from the group. Use leave instead if you want to exit.";
        doThrow(new CannotKickSelfException())
                .when(groupKickService)
                .kickMember(GROUP_ID, GROUP_ADMIN, GROUP_ADMIN_USERNAME);

        mockMvc.perform(delete("/groups/1/members/{username}", GROUP_ADMIN_USERNAME))
                .andExpectAll(status().isConflict(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_MEMBER_USERNAME)
    void kickMemberByNonAdminReturnsForbidden() throws Exception {
        String message = "Insufficient Permissions: Only the admin of the group can do this action";
        doThrow(new InsufficientGroupPermissionsException(message))
                .when(groupKickService)
                .kickMember(GROUP_ID, GROUP_MEMBER, GROUP_MEMBER_USERNAME);

        mockMvc.perform(delete("/groups/1/members/{username}", GROUP_MEMBER_USERNAME))
                .andExpectAll(status().isForbidden(), jsonPath("$.detail").value(message));
    }

    @Test
    @WithMockUser(username = GROUP_ADMIN_USERNAME)
    void kickMemberUnknownTargetReturnsNotFound() throws Exception {
        doThrow(new MemberNotFoundException(GROUP_ID, "nonexistent"))
                .when(groupKickService)
                .kickMember(GROUP_ID, GROUP_ADMIN, "nonexistent");

        mockMvc.perform(delete("/groups/1/members/{username}", "nonexistent")).andExpectAll(status().isNotFound());
    }
}
