package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.DuplicateEntityException;
import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardCreateDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;

public interface RewardService {
    RewardDTO createReward(Long groupId, RewardCreateDTO dto, Long userId)
            throws NoSuchEntityException, MissingPermissionsException, DuplicateEntityException;
}
