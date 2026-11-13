import { useGetBalance, useGetMovements } from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { formatDateTime } from "@/config/date";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./PointMovements.module.css";

const formatDate = (date: string) => new Date(date).toLocaleString();

export const PointMovements = ({ groupId }: { groupId: number }) => {
  const movementsQuery = useGetMovements(groupId, { fetcher: orvalFetcher });
  const balanceQuery = useGetBalance(groupId, { fetcher: orvalFetcher });

  const movements = movementsQuery.data?.data ?? [];
  const balance = balanceQuery.data?.data;
  const upcomingExpirations = balance?.upcomingExpirations ?? [];

  return (
    <div className={styles.layout}>
      <section className={styles.card} aria-labelledby="balance-heading">
        <h2 id="balance-heading" className={styles.cardTitle}>
          Balance and expirations
        </h2>

        {balanceQuery.isError ? (
          <p className={styles.error} role="alert">
            {getApiErrorMessage(balanceQuery.error)}
          </p>
        ) : balanceQuery.isLoading ? (
          <p className={styles.loading}>Loading balance…</p>
        ) : balance ? (
          <>
            <p className={styles.balanceSummary}>
              Your balance in this group is <strong>{balance.groupBalance ?? 0} pts</strong>.
            </p>

            {balance.expiringSoonPoints ? (
              <p className={styles.expiringSoon}>
                <strong>{balance.expiringSoonPoints} pts</strong> expire soon
                {balance.nextExpirationDate ? `, starting on ${formatDate(balance.nextExpirationDate)}` : ""}.
              </p>
            ) : (
              <p className={styles.empty}>No points are expiring soon.</p>
            )}

            {upcomingExpirations.length > 0 && (
              <>
                <h3 className={styles.subheading}>Upcoming expirations</h3>
                <ul className={styles.expirationList}>
                  {upcomingExpirations.map((expiration) => (
                    <li className={styles.expirationRow} key={expiration.expiresAt}>
                      <span>{expiration.expiresAt ? formatDate(expiration.expiresAt) : ""}</span>
                      <span className={styles.expirationAmount}>{expiration.amount ?? 0} pts</span>
                    </li>
                  ))}
                </ul>
              </>
            )}
          </>
        ) : null}
      </section>

      <section className={styles.card} aria-labelledby="movements-heading">
        <h2 id="movements-heading" className={styles.cardTitle}>
          Your movements
        </h2>
        {movementsQuery.isError ? (
          <p className={styles.error} role="alert">
            {getApiErrorMessage(movementsQuery.error)}
          </p>
        ) : movementsQuery.isLoading ? (
          <p className={styles.loading}>Loading movements…</p>
        ) : movements.length === 0 ? (
          <p className={styles.empty}>You haven't made any point movements in this group yet.</p>
        ) : (
          <ul className={styles.list}>
            {movements.map((item) => (
              <li className={styles.row} key={item.id}>
                <span className={styles.reason}>{item.reason ?? "Movement"}</span>
                <span className={styles.description}>
                  {item.description ?? ""}
                  {item.amount! >= 0 && item.expiresAt ? ` · Expires ${formatDate(item.expiresAt)}` : ""}
                </span>
                <span className={styles.amount} data-direction={item.amount! >= 0 ? "in" : "out"}>
                  {item.amount! >= 0 ? "+" : "−"}
                  {Math.abs(item.amount!)} pts
                </span>
                <span className={styles.date}>{item.createdAt ? formatDate(item.createdAt) : ""}</span>
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
};
