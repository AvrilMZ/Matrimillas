package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ar.uba.fi.ingsoft1.product_example.model.group.CannotKickSelfException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupExitReason;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.group.MemberNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupMemberRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class GroupKickServiceTest {

    private static final Long GROUP_ID = 1L;
    private static final Long ACTOR_ID = 10L;
    private static final Long TARGET_ID = 20L;

    private GroupRepository groupRepository;
    private GroupMemberRepository groupMemberRepository;
    private GroupService groupService;
    private GroupMemberSettlementService settlementService;
    private GroupDissolutionService groupDissolutionService;
    private GroupKickService kickService;

    private Group group;
    private User actorUser;
    private User targetUser;
    private GroupMember actorMember;
    private GroupMember targetMember;

    @BeforeEach
    void setup() {
        groupRepository = mock();
        groupMemberRepository = mock();
        groupService = mock();
        settlementService = mock();
        groupDissolutionService = mock();
        kickService = new GroupKickServiceImpl(
                groupRepository, groupMemberRepository, groupService, settlementService, groupDissolutionService);

        actorUser = new User("actor", "Actor", "actor@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(actorUser, "id", ACTOR_ID);
        targetUser = new User("target", "Target", "target@example.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(targetUser, "id", TARGET_ID);

        group = new Group("Group", actorUser);
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
        actorMember = group.addMember(actorUser, GroupRole.ADMIN);
        ReflectionTestUtils.setField(actorMember, "id", 100L);
        targetMember = group.addMember(targetUser, GroupRole.MEMBER);
        ReflectionTestUtils.setField(targetMember, "id", 200L);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "target"))
                .thenReturn(Optional.of(targetMember));
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "actor"))
                .thenReturn(Optional.of(actorMember));
        when(settlementService.calculateCurrentPoints(targetMember)).thenReturn(0.0);
    }

    @Test
    void kickMemberRejectsUnknownGroup() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(GroupNotFoundException.class, () -> kickService.kickMember(GROUP_ID, ACTOR_ID, "target"));

        assertTrue(targetMember.isActive());
    }

    @Test
    void kickMemberRejectsNonAdminActor() throws Exception {
        when(groupService.requireAdmin(GROUP_ID, ACTOR_ID))
                .thenThrow(new InsufficientGroupPermissionsException("Only the admin can kick members"));

        assertThrows(
                InsufficientGroupPermissionsException.class,
                () -> kickService.kickMember(GROUP_ID, ACTOR_ID, "target"));

        assertTrue(targetMember.isActive());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void kickMemberRejectsTargetNotFound() {
        when(groupMemberRepository.findByGroupIdAndUsernameAndActiveTrue(GROUP_ID, "missing"))
                .thenReturn(Optional.empty());

        assertThrows(MemberNotFoundException.class, () -> kickService.kickMember(GROUP_ID, ACTOR_ID, "missing"));

        assertTrue(targetMember.isActive());
    }

    @Test
    void kickMemberRejectsSelfKick() {
        assertThrows(CannotKickSelfException.class, () -> kickService.kickMember(GROUP_ID, ACTOR_ID, "actor"));

        assertTrue(actorMember.isActive());
        verify(groupMemberRepository, never()).save(any(GroupMember.class));
    }

    @Test
    void kickMemberDeactivatesTargetAndSettlesPoints() throws Exception {
        when(settlementService.calculateCurrentPoints(targetMember)).thenReturn(30.0);

        kickService.kickMember(GROUP_ID, ACTOR_ID, "target");

        assertFalse(targetMember.isActive());
        verify(settlementService).settle(targetMember, 30.0, GroupExitReason.EXPULSION);
        verify(groupMemberRepository).save(targetMember);
    }

    @Test
    void kickMemberSettlesZeroPointsWhenTargetHasNegativeBalance() throws Exception {
        when(settlementService.calculateCurrentPoints(targetMember)).thenReturn(-10.0);

        kickService.kickMember(GROUP_ID, ACTOR_ID, "target");

        assertFalse(targetMember.isActive());
        verify(settlementService).settle(targetMember, 0.0, GroupExitReason.EXPULSION);
        verify(groupMemberRepository).save(targetMember);
    }
}
