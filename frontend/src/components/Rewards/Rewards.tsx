import { useGetRewards } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import { QueryBoundary } from "../QueryBoundary/QueryBoundary";
import styles from "./Rewards.module.css";

type RewardsProps = {
  groupId: number;
};

export const Rewards = ({ groupId }: RewardsProps) => {
  const rewardQuery = useGetRewards(groupId, { fetcher: orvalFetcher });

  return (
    <section className={styles.container} aria-label="Rewards">
      <QueryBoundary query={rewardQuery}>
        {(response) => {
          const rewards = response.data;

          if (rewards.length === 0) {
            return <p className={styles.emptyState}>This group has no rewards yet.</p>;
          }

          return (
            <ul className={styles.list}>
              {rewards.map((reward, index) => (
                <li className={styles.card} key={reward.id ?? `${reward.name}-${index}`}>
                  <span className={styles.name}>{reward.name}</span>
                  <strong className={styles.cost}>{reward.cost} pts</strong>
                </li>
              ))}
            </ul>
          );
        }}
      </QueryBoundary>
    </section>
  );
};
