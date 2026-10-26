package ar.uba.fi.ingsoft1.product_example.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.InsufficientGroupPermissionsException;
import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import ar.uba.fi.ingsoft1.product_example.model.user.User;
import ar.uba.fi.ingsoft1.product_example.model.user.UserRole;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.RewardRepository;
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
    private GroupServiceImpl groupService;

    private RewardService rewardService;

    private Group group;

    @BeforeEach
    void setup() {
        rewardRepository = mock();
        groupRepository = mock();
        groupService = mock();

        rewardService = new RewardServiceImpl(rewardRepository, groupRepository, groupService);

        group = new Group("group_1", admin());
        ReflectionTestUtils.setField(group, "id", GROUP_ID);
    }

    private User admin() {
        User user = new User("user_1", "user_1", "admin@test.com", "password", UserRole.USER);
        ReflectionTestUtils.setField(user, "id", ADMIN_ID);
        return user;
    }

    private RewardCreateDTO createDTO(String name) {
        return new RewardCreateDTO(name, 50);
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

        RewardDTO result = rewardService.createReward(GROUP_ID, createDTO("Cinema"), ADMIN_ID);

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

        RewardCreateDTO dto = createDTO("Cinema");
        assertThrows(MissingPermissionsException.class, () -> rewardService.createReward(GROUP_ID, dto, MEMBER_ID));

        verify(rewardRepository, never()).save(any(Reward.class));
        verify(rewardRepository, never()).existsByGroupIdAndNameIgnoringCase(any(), any());
    }

    @Test
    void createRewardForNonExistingGroupThrowsNotFound() throws Exception {
        when(groupRepository.findById(MISSING_GROUP_ID)).thenReturn(Optional.empty());

        RewardCreateDTO dto = createDTO("Cinema");
        assertThrows(NoSuchEntityException.class, () -> rewardService.createReward(MISSING_GROUP_ID, dto, ADMIN_ID));

        verify(groupService, never()).requireAdmin(any(Long.class), any());
        verify(rewardRepository, never()).save(any(Reward.class));
    }

    @Test
    void createRewardWithDuplicatedNameThrowsDuplicateEntityException() throws Exception {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(rewardRepository.existsByGroupIdAndNameIgnoringCase(GROUP_ID, "Cinema"))
                .thenReturn(true);

        RewardCreateDTO dto = createDTO("Cinema");
        assertThrows(DuplicateEntityException.class, () -> rewardService.createReward(GROUP_ID, dto, ADMIN_ID));

        verify(rewardRepository, never()).save(any(Reward.class));
    }
}
