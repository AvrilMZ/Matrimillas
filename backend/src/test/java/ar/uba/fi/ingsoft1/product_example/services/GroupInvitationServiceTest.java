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

import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupInvitation;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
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
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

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
    private static final String INVITER = "inviter";
    private static final String INVITED = "invited";
    private static final String INVITED_EMAIL = "invited@example.com";
    private static final String RAW_TOKEN = "raw-invitation-token";

    private GroupInvitationRepository invitationRepository;
    private GroupMemberRepository groupMemberRepository;
    private InvitationMailService mailService;

    private GroupInvitationService invitationService;

    private Group group;
    private User invitedUser;

    @BeforeEach
    void setup() {
        invitationRepository = mock();
        groupMemberRepository = mock();
        mailService = mock();

        invitationService = new GroupInvitationService(invitationRepository, groupMemberRepository, mailService);
        ReflectionTestUtils.setField(invitationService, "invitationExpiration", Duration.ofHours(168));

        group = new Group(GROUP_NAME, INVITER);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);

        invitedUser = new User(INVITED, "invited", INVITED_EMAIL, "password", UserRole.USER);
    }

    /** Builds a pending invitation for the group, addressed to INVITED, valid for one week. */
    private GroupInvitation aPendingInvitation() {
        return new GroupInvitation(
                group, INVITER, INVITED, "token-hash", Instant.now().plus(Duration.ofDays(7)));
    }

    /* ====== INVITATION CREATION TESTS - SCRUM-50 ====== */

    /**
     * S-50 | "The system must send the invitation link via email to the selected user"
     *
     * Test: Creating an invitation mails the invited user, naming the group the
     * invitation belongs to.
     */
    @Test
    void createInviteMailsTheInvitedUser() {
        invitationService.createInvite(group, INVITER, invitedUser);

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
    void getInvitationDetailsReturnsGroupNameAndInviter() {
        when(invitationRepository.findByTokenHash(anyString())).thenReturn(Optional.of(aPendingInvitation()));

        InvitationDetailsDTO details = invitationService.getInvitationDetails(RAW_TOKEN);

        assertEquals(GROUP_NAME, details.groupName());
        assertEquals(INVITER, details.inviterUsername());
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
    void acceptInvitationAddsTheUserToTheGroup() {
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
        when(invitationRepository.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(aPendingInvitation()));
        when(groupMemberRepository.existsByGroupIdAndUsername(GROUP_ID, INVITED))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class, () -> invitationService.acceptInvitation(RAW_TOKEN, INVITED));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }
}
