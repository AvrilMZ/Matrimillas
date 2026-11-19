import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import {
  getGetBalanceQueryKey,
  getGetTransfersQueryKey,
  useGetBalance,
  useGetGroupById,
  useGetMembers,
  useGetTransfers,
  useGetUser,
  useTransfer,
} from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { formatDateTime } from "@/config/date";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./PointTransfers.module.css";

export const PointTransfers = ({ groupId }: { groupId: number }) => {
  const queryClient = useQueryClient();
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const groupQuery = useGetGroupById(groupId, { fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const transfersQuery = useGetTransfers(groupId, { fetcher: orvalFetcher });
  const balanceQuery = useGetBalance(groupId, { fetcher: orvalFetcher });
  const [toUsername, setToUsername] = useState("");
  const [amount, setAmount] = useState("");
  const [lastTransfer, setLastTransfer] = useState<string | null>(null);

  const transfer = useTransfer({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (_response, variables) => {
        setLastTransfer(`You sent ${variables.data.amount} pts to ${variables.data.toUsername}.`);
        setAmount("");
        queryClient.invalidateQueries({ queryKey: getGetBalanceQueryKey(groupId) });
        queryClient.invalidateQueries({ queryKey: getGetTransfersQueryKey(groupId) });
      },
    },
  });

  const currentUsername = userQuery.data?.data.username;
  const balance = balanceQuery.data?.data.groupBalance;
  const debtLimit = groupQuery.data?.data.debtLimit;
  const recipients = (membersQuery.data?.data ?? [])
    .map((member) => member.username)
    .filter((username): username is string => !!username && username !== currentUsername);
  const transfers = transfersQuery.data?.data ?? [];

  return (
    <div className={styles.layout}>
      <section className={styles.card} aria-labelledby="send-points-heading">
        <h2 id="send-points-heading" className={styles.cardTitle}>
          Send points
        </h2>
        <p className={styles.cardDescription}>
          Your balance in this group is <strong>{balance ?? "…"} pts</strong>. You can go down to{" "}
          <strong>-{debtLimit ?? "…"} pts</strong>.
        </p>

        <form
          className={styles.form}
          onSubmit={(event) => {
            event.preventDefault();
            setLastTransfer(null);
            transfer.mutate({ groupId, data: { toUsername, amount: Number(amount) } });
          }}
        >
          <label className={styles.field}>
            <span className={styles.label}>Recipient</span>
            <select
              className={styles.input}
              required
              value={toUsername}
              onChange={(event) => setToUsername(event.target.value)}
            >
              <option value="">Choose a member</option>
              {recipients.map((username) => (
                <option key={username} value={username}>
                  {username}
                </option>
              ))}
            </select>
          </label>
          <label className={styles.field}>
            <span className={styles.label}>Points</span>
            <input
              className={styles.input}
              type="number"
              min={1}
              required
              value={amount}
              onChange={(event) => setAmount(event.target.value)}
            />
          </label>
          <button className={styles.button} type="submit" disabled={transfer.isPending}>
            Transfer
          </button>
        </form>

        {transfer.isError && (
          <p className={styles.error} role="alert">
            {getApiErrorMessage(transfer.error)}
          </p>
        )}
        {lastTransfer && (
          <p className={styles.success} role="status">
            {lastTransfer}
          </p>
        )}
      </section>

      <section className={styles.card} aria-labelledby="history-heading">
        <h2 id="history-heading" className={styles.cardTitle}>
          History
        </h2>
        {transfers.length === 0 ? (
          <p className={styles.empty}>No transfers yet.</p>
        ) : (
          <ul className={styles.list}>
            {transfers.map((item) => {
              const direction =
                item.toUsername === currentUsername ? "in" : item.fromUsername === currentUsername ? "out" : "other";
              const sign = direction === "in" ? "+" : direction === "out" ? "−" : "";
              return (
                <li className={styles.row} key={item.id}>
                  <span className={styles.who}>
                    {item.fromUsername} → {item.toUsername}
                  </span>
                  <span className={styles.amount} data-direction={direction}>
                    {sign}
                    {item.amount} pts
                  </span>
                  <span className={styles.date}>{item.createdAt ? formatDateTime(item.createdAt) : ""}</span>
                </li>
              );
            })}
          </ul>
        )}
      </section>
    </div>
  );
};
