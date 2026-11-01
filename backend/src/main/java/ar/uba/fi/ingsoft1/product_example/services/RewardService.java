package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.ConflictException;
import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;
import java.util.List;

public interface RewardService {
    RewardDTO createReward(Long groupId, RewardCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, DuplicateEntityException;

    List<RewardDTO> getRewards(Long groupId, Long userId) throws NoSuchEntityException, MissingPermissionsException;

    void redeemReward(Long groupId, Long userId, Long rewardId)
            throws NoSuchEntityException, MissingPermissionsException, ConflictException;
}
