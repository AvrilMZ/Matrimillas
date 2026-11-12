import { useGetMovements } from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { formatDateTime } from "@/config/date";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./PointMovements.module.css";

export const PointMovements = ({ groupId }: { groupId: number }) => {
  const movementsQuery = useGetMovements(groupId, { fetcher: orvalFetcher });

  const movements = movementsQuery.data?.data ?? [];

  if (movementsQuery.isError) {
    return (
      <p className={styles.error} role="alert">
        {getApiErrorMessage(movementsQuery.error)}
      </p>
    );
  }

  if (movementsQuery.isLoading) {
    return <p className={styles.loading}>Loading movements…</p>;
  }

  return (
    <div className={styles.layout}>
      <section className={styles.card} aria-labelledby="movements-heading">
        <h2 id="movements-heading" className={styles.cardTitle}>
          Your movements
        </h2>
        {movements.length === 0 ? (
          <p className={styles.empty}>You haven't made any point movements in this group yet.</p>
        ) : (
          <ul className={styles.list}>
            {movements.map((item) => (
              <li className={styles.row} key={item.id}>
                <span className={styles.reason}>{item.reason ?? "Movement"}</span>
                <span className={styles.description}>{item.description ?? ""}</span>
                <span className={styles.amount} data-direction={item.amount! >= 0 ? "in" : "out"}>
                  {item.amount! >= 0 ? "+" : "−"}
                  {Math.abs(item.amount!)} pts
                </span>
                <span className={styles.date}>{item.createdAt ? formatDateTime(item.createdAt) : ""}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
};
