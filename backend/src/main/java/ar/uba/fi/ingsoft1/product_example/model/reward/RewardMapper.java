package ar.uba.fi.ingsoft1.product_example.model.reward;

import ar.uba.fi.ingsoft1.product_example.schemas.reward.RewardDTO;

public class RewardMapper {
    public static RewardDTO toRewardDTO(Reward reward) {
        return new RewardDTO(reward.getId(), reward.getGroup().getId(), reward.getName(), reward.getCost());
    }
}
