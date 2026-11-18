package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupMember;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.movement.PointMovementType;
import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import ar.uba.fi.ingsoft1.product_example.model.reward.RewardMapper;
import ar.uba.fi.ingsoft1.product_example.model.reward.RewardNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.user.exception.DebtLimitExceededException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import ar.uba.fi.ingsoft1.product_example.services.repositories.GroupRepository;
import ar.uba.fi.ingsoft1.product_example.services.repositories.RewardRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class RewardServiceImpl implements RewardService {

    private final RewardRepository rewardRepository;
    private final GroupRepository groupRepository;
    private final GroupService groupService;
    private final GroupMemberSettlementService settlementService;
    private final PointMovementService pointMovementService;
    private final DebtAlertService debtAlertService;

    @Override
    public RewardDTO createReward(Long groupId, RewardCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, DuplicateEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireAdmin(groupId, userId);
        String name = dto.name().trim();

        if (rewardRepository.existsByGroupIdAndNameIgnoringCase(groupId, name)) {
            throw new DuplicateEntityException(name, "A reward with the name '%s' already exists".formatted(name));
        }

        Reward newReward = rewardRepository.save(new Reward(group, name, dto.cost()));
        return RewardMapper.toRewardDTO(newReward);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RewardDTO> getRewards(Long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
        groupService.requireMember(groupId, userId);

        return rewardRepository.findAllByGroupIdOrderByCostAscNameAsc(groupId).stream()
                .map(RewardMapper::toRewardDTO)
                .toList();
    }

    @Override
    public void redeemReward(Long groupId, Long userId, Long rewardId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException {
        if (!groupRepository.existsById(groupId)) {
            throw new GroupNotFoundException(groupId);
        }
        GroupMember member = groupService.requireMember(groupId, userId);

        if (member.getGroup().isDissolved()) {
            throw new ConflictException("The group is dissolved");
        }

        Reward reward = rewardRepository
                .findByIdAndGroupId(rewardId, groupId)
                .orElseThrow(() -> new RewardNotFoundException(rewardId));

        double memberPoints = settlementService.calculateCurrentPoints(member);
        double pointsAfterRedeem = memberPoints - reward.getCost();
        int debtLimit = reward.getGroup().getDebtLimit();
        if (pointsAfterRedeem < -debtLimit) {
            throw new DebtLimitExceededException(-debtLimit - pointsAfterRedeem);
        }

        member.getUser().losePoints(reward.getCost());
        pointMovementService.recordMovement(
                groupId,
                member.getUser().getUsername(),
                PointMovementType.REWARD,
                "Reward redeemed",
                "Reward \"" + reward.getName() + "\" was redeemed and you spent " + reward.getCost() + " points.",
                -reward.getCost());
        debtAlertService.evaluate(member);
    }
}
