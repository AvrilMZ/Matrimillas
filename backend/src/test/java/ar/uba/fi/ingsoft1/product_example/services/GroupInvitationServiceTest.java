package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupInvitation;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InvitationNoLongerValidException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.InvitationDetailsDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupInvitationRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * Unit Tests
 * SCRUM-50: Group invitation
 *
 * The repositories and the mail service are mocked; only the invitation logic is
 * verified.
 */
class GroupInvitationServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final String GROUP_NAME = "group-01";
    private static final Long INVITER = 10L;
    private static final Long INVITED = 20L;
    private static final String INVITED_EMAIL = "invited@example.com";
    private static final String RAW_TOKEN = "raw-invitation-token";

    private GroupInvitationRepository invitationRepository;
    private GroupMemberRepository groupMemberRepository;
    private InvitationMailService mailService;
    private UserService userService;

    private GroupInvitationService invitationService;

    private Group group;
    private GroupMember inviter;
    private User invitedUser;

    @BeforeEach
    void setup() throws Exception {
        invitationRepository = mock();
        groupMemberRepository = mock();
        mailService = mock();
        userService = mock();

        invitationService =
                new GroupInvitationServiceImpl(invitationRepository, groupMemberRepository, mailService, userService);
        ReflectionTestUtils.setField(invitationService, "invitationExpiration", Duration.ofHours(168));

        User inviterUser = new User("inviter", "inviter", "inviter@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(inviterUser, "id", INVITER);
        group = new Group(GROUP_NAME, inviterUser);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        inviter = group.addMember(inviterUser, GroupRole.ADMIN);

        invitedUser = new User("invited", "invited", INVITED_EMAIL, "password", UserRole.USER, null);
        ReflectionTestUtils.setField(invitedUser, "id", INVITED);
        when(userService.findById(INVITER)).thenReturn(inviterUser);
        when(userService.findById(INVITED)).thenReturn(invitedUser);
    }

    /** Builds a pending invitation for the group, addressed to INVITED, valid for one week. */
    private GroupInvitation aPendingInvitation() {
        return new GroupInvitation(
                inviter, invitedUser, "token-hash", Instant.now().plus(Duration.ofDays(7)));
    }

    /* ====== INVITATION CREATION TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "The system must send the invitation link via email to the selected user"
     *
     * Test: Creating an invitation mails the invited user, naming the group the
     * invitation belongs to.
     */
    @Test
    void createInviteMailsTheInvitedUser() throws Exception {
        invitationService.createInvite(inviter, invitedUser);

        verify(mailService).sendInvitation(eq(INVITED_EMAIL), eq(GROUP_NAME), anyString());
    }

    /* ====== INVITATION DETAILS TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "The invited user, when accessing the link, must see a popup with the name of the
     * group and the option to accept"
     *
     * Test: Opening the link resolves the token into the group name and the inviter,
     * which is what the popup needs to display.
     */
    @Test
    void getInvitationDetailsReturnsGroupNameAndInviter() throws Exception {
        when(invitationRepository.findByTokenHash(anyString())).thenReturn(Optional.of(aPendingInvitation()));

        InvitationDetailsDTO details = invitationService.getInvitationDetails(RAW_TOKEN);

        assertEquals(GROUP_NAME, details.groupName());
        assertEquals("inviter", details.inviterUsername());
    }

    /* ====== INVITATION ACCEPTANCE TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "When accepting the invitation, the user must be added automatically
     * to the group"
     *
     * Test: Accepting adds the invited user to the group and marks the invitation as
     * used, so the same link cannot serve twice.
     */
    @Test
    void acceptInvitationAddsTheUserToTheGroup() throws Exception {
        GroupInvitation invitation = aPendingInvitation();
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(invitation));

        invitationService.acceptInvitation(RAW_TOKEN, INVITED);

        verify(groupMemberRepository).save(any(GroupMember.class));
        assertTrue(invitation.isAccepted());
    }

    /**
     * S-50 | "The system must verify that the invited user exists and is not already
     * a member of the group"
     *
     * Test: Accepting an invitation when the user is already a member is answered
     * with 409 and does not duplicate the membership.
     */
    @Test
    void acceptInvitationWhenAlreadyAMemberIsRejected() {
        GroupMember alreadyMember = group.addMember(invitedUser, GroupRole.ADMIN);
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(aPendingInvitation()));
        when(groupMemberRepository.findByGroupIdAndUserId(GROUP_ID, INVITED)).thenReturn(Optional.of(alreadyMember));

        ConflictException exception =
                assertThrows(ConflictException.class, () -> invitationService.acceptInvitation(RAW_TOKEN, INVITED));

        assertEquals("The user already belongs to the group", exception.getMessage());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void acceptInvitationReactivatesAnInactiveMember() throws Exception {
        GroupMember formerMember = group.addMember(invitedUser, GroupRole.ADMIN);
        formerMember.leave();
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(aPendingInvitation()));
        when(groupMemberRepository.findByGroupIdAndUserId(GROUP_ID, INVITED)).thenReturn(Optional.of(formerMember));

        invitationService.acceptInvitation(RAW_TOKEN, INVITED);

        assertTrue(formerMember.isActive());
        assertEquals(GroupRole.MEMBER, formerMember.getRole());
        verify(groupMemberRepository).save(formerMember);
    }

    /* ====== DOMAIN ERROR TESTS - SCRUM-67 ====== */

    @Test
    void createInviteWhenThereIsAPendingInvitationIsRejected() {
        when(invitationRepository.existsPendingInvitation(eq(GROUP_ID), eq(INVITED), any(Instant.class)))
                .thenReturn(true);

        ConflictException exception =
                assertThrows(ConflictException.class, () -> invitationService.createInvite(inviter, invitedUser));

        assertEquals("There is already an active invitation for the user", exception.getMessage());
        verify(invitationRepository, never()).save(any(GroupInvitation.class));
        verify(mailService, never()).sendInvitation(anyString(), anyString(), anyString());
    }

    @Test
    void getInvitationDetailsWithUnknownTokenIsNotFound() {
        when(invitationRepository.findByTokenHash(anyString())).thenReturn(Optional.empty());

        NoSuchEntityException exception =
                assertThrows(NoSuchEntityException.class, () -> invitationService.getInvitationDetails(RAW_TOKEN));

        assertEquals("Invitation not found", exception.getMessage());
    }

    @Test
    void getInvitationDetailsOfExpiredInvitationIsNoLongerValid() {
        GroupInvitation expired = new GroupInvitation(
                inviter, invitedUser, "token-hash", Instant.now().minus(Duration.ofDays(1)));
        when(invitationRepository.findByTokenHash(anyString())).thenReturn(Optional.of(expired));

        InvitationNoLongerValidException exception = assertThrows(
                InvitationNoLongerValidException.class, () -> invitationService.getInvitationDetails(RAW_TOKEN));

        assertEquals("The invitation has expired or has already been accepted", exception.getMessage());
    }

    @Test
    void acceptInvitationWithUnknownTokenIsNotFound() {
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.empty());

        NoSuchEntityException exception =
                assertThrows(NoSuchEntityException.class, () -> invitationService.acceptInvitation(RAW_TOKEN, INVITED));

        assertEquals("Invitation not found", exception.getMessage());
    }

    @Test
    void acceptAlreadyAcceptedInvitationIsNoLongerValid() {
        GroupInvitation accepted = aPendingInvitation();
        accepted.accept(Instant.now());
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(accepted));

        InvitationNoLongerValidException exception = assertThrows(
                InvitationNoLongerValidException.class, () -> invitationService.acceptInvitation(RAW_TOKEN, INVITED));

        assertEquals("The invitation has expired or has already been accepted", exception.getMessage());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void acceptInvitationAddressedToAnotherUserIsForbidden() {
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(aPendingInvitation()));

        MissingPermissionsException exception = assertThrows(
                MissingPermissionsException.class, () -> invitationService.acceptInvitation(RAW_TOKEN, INVITER));

        assertEquals("The invitation does not correspond to the authenticated user", exception.getMessage());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }
}
