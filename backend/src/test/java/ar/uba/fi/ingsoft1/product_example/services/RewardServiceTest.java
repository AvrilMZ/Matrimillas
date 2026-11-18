package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import ar.uba.fi.ingsoft1.product_example.model.reward.RewardNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.RewardRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

public class RewardServiceTest {
    private static final Long GROUP_ID = 1L;
    private static final Long REWARD_ID = 10L;
    private static final Long MISSING_GROUP_ID = 99L;
    private static final Long ADMIN_ID = 1L;
    private static final Long MEMBER_ID = 2L;
    private static final Long OUTSIDER_ID = 4L;

    private RewardRepository rewardRepository;
    private GroupRepository groupRepository;
    private GroupService groupService;
    private GroupMemberSettlementService settlementService;
    private PointMovementService pointMovementService;
    private DebtAlertService debtAlertService;
    private RewardService rewardService;

    private Group group;

    @BeforeEach
    void setup() {
        rewardRepository = mock();
        groupRepository = mock();
        groupService = mock();
        settlementService = mock();
        pointMovementService = mock();
        debtAlertService = mock();

        rewardService = new RewardServiceImpl(
                rewardRepository,
                groupRepository,
                groupService,
                settlementService,
                pointMovementService,
                debtAlertService);

        group = new Group("group_1", admin());
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    private RewardCreateDTO createDTO() {
        return new RewardCreateDTO("Cinema", 50);
    }

    private Reward reward(Long rewardId, String name, Integer cost) {
        Reward reward = new Reward(group, name, cost);
        ReflectionTestUtils.setField(reward, "id", rewardId);
        return reward;
    }

    private User admin() {
        User user = new User("user_1", "user_1", "admin@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", ADMIN_ID);
        return user;
    }

    private GroupMember member() {
        User user = new User("user_2", "user_2", "member@test.com", "password", UserRole.USER, null);
        ReflectionTestUtils.setField(user, "id", MEMBER_ID);
        return new GroupMember(group, user, GroupRole.MEMBER);
    }

    private GroupMember givenMemberCanRedeem(double currentPoints, int cost) throws Exception {
        GroupMember member = member();
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupService.requireMember(GROUP_ID, MEMBER_ID)).thenReturn(member);
        when(rewardRepository.findByIdAndGroupId(REWARD_ID, GROUP_ID))
                .thenReturn(Optional.of(reward(REWARD_ID, "Cinema", cost)));
        when(settlementService.calculateCurrentPoints(member)).thenReturn(currentPoints);
        return member;
    }

    /* ====== CREATE REWARDS ====== */

    @Test
    void createRewardPersistsAndReturnsDto() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(rewardRepository.existsByGroupIdAndNameIgnoringCase(GROUP_ID, "Cinema"))
                .thenReturn(false);
        when(rewardRepository.save(any(Reward.class))).thenAnswer(invocation -> {
            Reward toSave = invocation.getArgument(0);
            ReflectionTestUtils.setField(toSave, "id", REWARD_ID);
            return toSave;
        });

        RewardDTO result = rewardService.createReward(GROUP_ID, createDTO(), ADMIN_ID);

        assertEquals(REWARD_ID, result.id());
        assertEquals(GROUP_ID, result.groupId());
        assertEquals("Cinema", result.name());
        assertEquals(50, result.cost());
        verify(groupService).requireAdmin(GROUP_ID, ADMIN_ID);
    }

    @Test
    void createRewardAsNonAdminThrowsMissingPermissions() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        doThrow(new InsufficientGroupPermissionsException("Only the admin of the group can do this action"))
                .when(groupService)
                .requireAdmin(GROUP_ID, MEMBER_ID);

        RewardCreateDTO dto = createDTO();
        assertThrows(MissingPermissionsException.class, () -> rewardService.createReward(GROUP_ID, dto, MEMBER_ID));

        verify(rewardRepository, never()).save(any(Reward.class));
        verify(rewardRepository, never()).existsByGroupIdAndNameIgnoringCase(any(), any());
    }

    @Test
    void createRewardForNonExistingGroupThrowsNotFound() throws Exception {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        RewardCreateDTO dto = createDTO();
        assertThrows(NoSuchEntityException.class, () -> rewardService.createReward(MISSING_GROUP_ID, dto, ADMIN_ID));

        verify(groupService, never()).requireAdmin(any(Long.class), any());
        verify(rewardRepository, never()).save(any(Reward.class));
    }

    @Test
    void createRewardWithDuplicatedNameThrowsDuplicateEntityException() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(rewardRepository.existsByGroupIdAndNameIgnoringCase(GROUP_ID, "Cinema"))
                .thenReturn(true);

        RewardCreateDTO dto = createDTO();
        assertThrows(DuplicateEntityException.class, () -> rewardService.createReward(GROUP_ID, dto, ADMIN_ID));

        verify(rewardRepository, never()).save(any(Reward.class));
    }

    /* ====== GET REWARDS ====== */

    @Test
    void getRewardsReturnsGroupAvailableRewardsForMember() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(rewardRepository.findAllByGroupIdOrderByCostAscNameAsc(GROUP_ID))
                .thenReturn(List.of(reward(10L, "Cinema", 50), reward(11L, "Go out with friends", 30)));

        List<RewardDTO> result = rewardService.getRewards(GROUP_ID, MEMBER_ID);

        assertEquals(
                List.of(
                        new RewardDTO(10L, GROUP_ID, "Cinema", 50),
                        new RewardDTO(11L, GROUP_ID, "Go out with friends", 30)),
                result);
        verify(groupService).requireMember(GROUP_ID, MEMBER_ID);
    }

    @Test
    void getRewardsWithoutRewardsReturnsEmptyList() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(rewardRepository.findAllByGroupIdOrderByCostAscNameAsc(GROUP_ID)).thenReturn(List.of());

        List<RewardDTO> result = rewardService.getRewards(GROUP_ID, MEMBER_ID);

        assertTrue(result.isEmpty());
        verify(groupService).requireMember(GROUP_ID, MEMBER_ID);
    }

    @Test
    void getRewardsAsOutsiderThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(groupService)
                .requireMember(GROUP_ID, OUTSIDER_ID);

        assertThrows(MissingPermissionsException.class, () -> rewardService.getRewards(GROUP_ID, OUTSIDER_ID));

        verify(rewardRepository, never()).findAllByGroupIdOrderByCostAscNameAsc(any(Long.class));
    }

    @Test
    void getRewardsFromMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(NoSuchEntityException.class, () -> rewardService.getRewards(MISSING_GROUP_ID, MEMBER_ID));

        verify(groupService, never()).requireMember(any(Long.class), any());
        verify(rewardRepository, never()).findAllByGroupIdOrderByCostAscNameAsc(any(Long.class));
    }

    /* ====== REDEEM REWARDS ====== */

    @Test
    void redeemRewardWithEnoughPointsRecordsRewardMovement() throws Exception {
        GroupMember member = givenMemberCanRedeem(100, 30);

        rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID);

        verify(pointMovementService)
                .recordMovement(
                        eq(GROUP_ID),
                        eq("user_2"),
                        eq(PointMovementType.REWARD),
                        eq("Reward redeemed"),
                        contains("Cinema"),
                        eq(-30.0));
        verify(debtAlertService).evaluate(member);
    }

    @Test
    void redeemRewardExceedingDebtLimitThrowsConflict() throws Exception {
        GroupMember member = givenMemberCanRedeem(10, 30);

        assertThrows(
                DebtLimitExceededException.class, () -> rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID));

        verifyNoInteractions(pointMovementService);
        verifyNoInteractions(debtAlertService);
    }

    @Test
    void redeemRewardDeductsUserBalance() throws Exception {
        GroupMember member = givenMemberCanRedeem(100, 30);
        member.getUser().credit(100);

        rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID);

        assertEquals(70, member.getUser().getBalance());
    }

    @Test
    void redeemRewardWhenAlreadyAtDebtLimitThrowsConflict() throws Exception {
        group.changeDebtLimit(50);
        GroupMember member = givenMemberCanRedeem(-50, 30);

        assertThrows(
                DebtLimitExceededException.class, () -> rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID));

        verifyNoInteractions(pointMovementService);
        verifyNoInteractions(debtAlertService);
    }

    @Test
    void redeemRewardReachingExactlyDebtLimitSucceeds() throws Exception {
        group.changeDebtLimit(50);
        GroupMember member = givenMemberCanRedeem(0, 50);

        rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID);

        verify(pointMovementService)
                .recordMovement(
                        eq(GROUP_ID),
                        eq("user_2"),
                        eq(PointMovementType.REWARD),
                        eq("Reward redeemed"),
                        contains("Cinema"),
                        eq(-50.0));
    }

    @Test
    void redeemSameRewardTwiceRecordsTwoMovements() throws Exception {
        GroupMember member = givenMemberCanRedeem(100, 50);

        rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID);
        rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID);

        verify(pointMovementService, times(2))
                .recordMovement(
                        eq(GROUP_ID),
                        eq("user_2"),
                        eq(PointMovementType.REWARD),
                        eq("Reward redeemed"),
                        contains("Cinema"),
                        eq(-50.0));
    }

    @Test
    void redeemRewardAsOutsiderThrowsMissingPermissions() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        doThrow(new InsufficientGroupPermissionsException("The user doesn't belong to the group"))
                .when(groupService)
                .requireMember(GROUP_ID, OUTSIDER_ID);

        assertThrows(
                MissingPermissionsException.class, () -> rewardService.redeemReward(GROUP_ID, OUTSIDER_ID, REWARD_ID));

        verify(settlementService, never()).calculateCurrentPoints(any());
    }

    @Test
    void redeemMissingRewardThrowsNotFound() throws Exception {
        when(groupRepository.existsById(GROUP_ID)).thenReturn(true);
        when(groupService.requireMember(GROUP_ID, MEMBER_ID)).thenReturn(member());
        when(rewardRepository.findByIdAndGroupId(REWARD_ID, GROUP_ID)).thenReturn(Optional.empty());

        assertThrows(RewardNotFoundException.class, () -> rewardService.redeemReward(GROUP_ID, MEMBER_ID, REWARD_ID));

        verify(settlementService, never()).calculateCurrentPoints(any());
    }

    @Test
    void redeemRewardFromMissingGroupThrowsNotFound() throws Exception {
        when(groupRepository.existsById(MISSING_GROUP_ID)).thenReturn(false);

        assertThrows(
                NoSuchEntityException.class, () -> rewardService.redeemReward(MISSING_GROUP_ID, MEMBER_ID, REWARD_ID));

        verify(groupService, never()).requireMember(any(Long.class), any());
    }
}
