import { useGetLeaderboard } from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./Leaderboard.module.css";

type LeaderboardProps = {
  groupId: number;
};

const numberFormatter = new Intl.NumberFormat(undefined, {
  maximumFractionDigits: 1,
});

export const Leaderboard = ({ groupId }: LeaderboardProps) => {
  const leaderboardQuery = useGetLeaderboard(groupId, { fetcher: orvalFetcher });

  if (leaderboardQuery.isPending) {
    return (
      <section className={styles.card} aria-live="polite">
        <p className={styles.empty}>Loading leaderboard...</p>
      </section>
    );
  }

  if (leaderboardQuery.isError) {
    return (
      <section className={styles.card}>
        <p className={styles.error} role="alert">
          {getApiErrorMessage(leaderboardQuery.error)}
        </p>
      </section>
    );
  }

  const leaderboard = leaderboardQuery.data.data;

  return (
    <section className={styles.card} aria-labelledby="leaderboard-heading">
      <div className={styles.header}>
        <h2 id="leaderboard-heading" className={styles.cardTitle}>
          Group ranking
        </h2>
        <span className={styles.count}>{leaderboard.length} members</span>
      </div>

      {leaderboard.length === 0 ? (
        <p className={styles.empty}>No members to rank yet.</p>
      ) : (
        <ol className={styles.list}>
          {leaderboard.map((entry) => (
            <li className={styles.row} data-current={entry.currentUser} key={`${entry.position}-${entry.displayName}`}>
              <span className={styles.position} aria-label={`Position ${entry.position}`}>
                {entry.position}
              </span>
              <span className={styles.name}>{entry.displayName}</span>
              {entry.currentUser && <span className={styles.currentBadge}>You</span>}
              <span className={styles.points}>{numberFormatter.format(entry.points)} pts</span>
            </li>
          ))}
        </ol>
      )}
    </section>
  );
};
