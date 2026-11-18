package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.CannotLeaveGroupException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.group.GroupLeavePreviewDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class GroupLeaveServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long MEMBER_ID = 10L;
    private static final Long OTHER_MEMBER_ID = 20L;

    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private GroupMemberSettlementService settlementService;
    private GroupDissolutionService groupDissolutionService;
    private GroupLeaveService leaveService;

    private Group group;
    private User memberUser;
    private GroupMember member;

    @BeforeEach
    void setup() {
        groupRepository = mock();
        groupMemberRepository = mock();
        settlementService = mock();
        groupDissolutionService = mock();
        leaveService = new GroupLeaveServiceImpl(
                groupRepository, groupMemberRepository, settlementService, groupDissolutionService);

        memberUser = new User("member", "Member", "member@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(memberUser, "id", MEMBER_ID);
        User otherUser = new User("other", "Other", "other@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(otherUser, "id", OTHER_MEMBER_ID);

        group = new Group("Group", memberUser);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        member = group.addMember(memberUser, GroupRole.MEMBER);
        ReflectionTestUtils.setField(member, "id", 100L);
        GroupMember otherMember = group.addMember(otherUser, GroupRole.REVIEWER);
        ReflectionTestUtils.setField(otherMember, "id", 200L);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.of(member));
        when(groupMemberRepository.countByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(2L);
        when(settlementService.calculateCurrentPoints(member)).thenReturn(0.0);
    }

    @Test
    void leaveGroupRejectsUnknownGroup() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null));
    }

    @Test
    void leaveGroupRejectsNonMember() {
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null));
    }

    @Test
    void leaveGroupDissolvesGroupWhenSoleMemberLeaves() throws Exception {
        when(groupMemberRepository.countByGroupIdAndActiveTrue(GROUP_ID)).thenReturn(1L);

        leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null);

        verify(groupDissolutionService).dissolveGroup(GROUP_ID);
    }

    @Test
    void leaveGroupRejectsNegativeGlobalBalance() {
        memberUser.losePoints(1);

        assertThrows(CannotLeaveGroupException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null));

        assertTrue(member.isActive());
    }

    @Test
    void leaveGroupRejectsNegativeGroupBalance() {
        when(settlementService.calculateCurrentPoints(member)).thenReturn(-10.0);

        assertThrows(CannotLeaveGroupException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null));

        assertTrue(member.isActive());
    }

    @Test
    void leaveGroupDeactivatesMemberAndSettlesGroupPoints() throws Exception {
        when(settlementService.calculateCurrentPoints(member)).thenReturn(30.0);

        leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null);

        assertFalse(member.isActive());
        verify(settlementService).settle(member, 30.0, GroupExitReason.VOLUNTARY_LEAVE);
        verify(groupMemberRepository).save(member);
    }

    @Test
    void leaveGroupTransfersAdminRoleToSelectedMember() throws Exception {
        member.changeRole(GroupRole.ADMIN);
        GroupMember newOwner = group.getMembers().get(1);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "other"))
                .thenReturn(Optional.of(newOwner));

        leaveService.leaveGroup(GROUP_ID, MEMBER_ID, "other");

        assertEquals(GroupRole.ADMIN, newOwner.getRole());
        assertFalse(member.isActive());
        verify(groupMemberRepository).save(newOwner);
    }

    @Test
    void leaveGroupRejectsAdminWithoutNewOwner() {
        member.changeRole(GroupRole.ADMIN);

        assertThrows(CannotLeaveGroupException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, null));

        assertTrue(member.isActive());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void leaveGroupRejectsUnknownNewOwner() {
        member.changeRole(GroupRole.ADMIN);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "missing"))
                .thenReturn(Optional.empty());

        assertThrows(MemberNotFoundException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, "missing"));

        assertTrue(member.isActive());
    }

    @Test
    void leaveGroupRejectsCurrentAdminAsNewOwner() {
        member.changeRole(GroupRole.ADMIN);
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "member"))
                .thenReturn(Optional.of(member));

        assertThrows(CannotLeaveGroupException.class, () -> leaveService.leaveGroup(GROUP_ID, MEMBER_ID, "member"));

        assertTrue(member.isActive());
    }

    @Test
    void getLeavePreviewReturnsCurrentGroupPoints() throws Exception {
        when(settlementService.calculateCurrentPoints(member)).thenReturn(30.0);

        GroupLeavePreviewDTO preview = leaveService.getLeavePreview(GROUP_ID, MEMBER_ID);

        assertEquals(30.0, preview.groupBalance());
    }

    @Test
    void getLeavePreviewRejectsUnknownGroup() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> leaveService.getLeavePreview(GROUP_ID, MEMBER_ID));
    }

    @Test
    void getLeavePreviewRejectsNonMember() {
        when(groupMemberRepository.findByGroupIdAndUserIdAndActiveTrue(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                InsufficientGroupPermissionsException.class, () -> leaveService.getLeavePreview(GROUP_ID, MEMBER_ID));
    }
}
