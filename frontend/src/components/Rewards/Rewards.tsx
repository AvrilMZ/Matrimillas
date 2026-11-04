import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { getGetRewardsQueryKey, useGetMembers, useGetRewards, useGetUser } from "@/api/model";
import { RewardDTO } from "@/api/schemas";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

import { RedeemRewardDialog } from "./RedeemRewardDialog";
import { RewardForm } from "./RewardForm";
import styles from "./Rewards.module.css";

type RewardsProps = {
  groupId: number;
};

export const Rewards = ({ groupId }: RewardsProps) => {
  const rewardQuery = useGetRewards(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const queryClient = useQueryClient();

  const [isFormOpen, setIsFormOpen] = useState(false);
  const [selectedReward, setSelectedReward] = useState<RewardDTO | null>(null);

  const currentUsername = userQuery.data?.data.username;
  const isAdmin =
    membersQuery.data?.data.some((member) => member.username === currentUsername && member.role === "ADMIN") ?? false;

  const invalidateRewards = () => queryClient.invalidateQueries({ queryKey: getGetRewardsQueryKey(groupId) });

  return (
    <section className={styles.container} aria-label="Rewards">
      {isAdmin && !isFormOpen && (
        <button className={styles.primaryButton} type="button" onClick={() => setIsFormOpen(true)}>
          New reward
        </button>
      )}

      {isFormOpen && (
        <RewardForm
          groupId={groupId}
          onCancel={() => setIsFormOpen(false)}
          onCreated={() => {
            setIsFormOpen(false);
            invalidateRewards();
          }}
        />
      )}

      {selectedReward && (
        <RedeemRewardDialog groupId={groupId} reward={selectedReward} onClose={() => setSelectedReward(null)} />
      )}
      <QueryBoundary query={rewardQuery}>
        {(response) => {
          const rewards = response.data;

          if (rewards.length === 0) {
            return <p className={styles.emptyState}>This group has no rewards yet.</p>;
          }

          return (
            <ul className={styles.list}>
              {rewards.map((reward, index) => (
                <li key={reward.id ?? `${reward.name}-${index}`}>
                  <button
                    className={styles.card}
                    type="button"
                    aria-label={`Redeem ${reward.name} for ${reward.cost} points`}
                    onClick={() => setSelectedReward(reward)}
                  >
                    <span className={styles.name}>{reward.name}</span>
                    <strong className={styles.cost}>{reward.cost} pts</strong>
                  </button>
                </li>
              ))}
            </ul>
          );
        }}
      </QueryBoundary>
    </section>
  );
};
