package ar.uba.fi.ingsoft1.product_example.model.reward;

import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;

public class RewardNotFoundException extends NoSuchEntityException {
    public RewardNotFoundException(Long rewardId) {
        super(rewardId, "Failed to find Reward with ID " + rewardId);
    }
}
