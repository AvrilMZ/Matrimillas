package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.model.group.Group;
import ar.uba.fi.ingsoft1.product_example.model.group.GroupNotFoundException;
import ar.uba.fi.ingsoft1.product_example.model.reward.Reward;
import ar.uba.fi.ingsoft1.product_example.model.reward.RewardMapper;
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
    private final GroupServiceImpl groupService;

    @Override
    public RewardDTO createReward(Long groupId, RewardCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, DuplicateEntityException {
        Group group = groupRepository.findById(groupId).orElseThrow(() -> new GroupNotFoundException(groupId));
        groupService.requireAdmin(groupId, userId);

        if (rewardRepository.existsByGroupIdAndNameIgnoringCase(groupId, dto.name())) {
            throw new DuplicateEntityException(
                    dto.name(), "A reward with the name '%s' already exists".formatted(dto.name()));
        }

        Reward newReward = rewardRepository.save(new Reward(group, dto.name(), dto.cost()));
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
}
