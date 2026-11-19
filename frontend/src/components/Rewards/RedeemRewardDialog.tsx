import { useQueryClient } from "@tanstack/react-query";
import { FormEvent, useEffect, useRef } from "react";

import {
  getGetBalanceQueryKey,
  getGetLeaderboardQueryKey,
  getGetLeavePreviewQueryKey,
  getGetMovementsQueryKey,
  useGetBalance,
  useRedeemReward,
} from "@/api/model";
import { RewardDTO } from "@/api/schemas";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./Rewards.module.css";

type RedeemRewardDialogProps = {
  groupId: number;
  reward: RewardDTO;
  onClose: () => void;
};

export const RedeemRewardDialog = ({ groupId, reward, onClose }: RedeemRewardDialogProps) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const queryClient = useQueryClient();
  const balanceQuery = useGetBalance(groupId, { fetcher: orvalFetcher });

  const groupBalance = balanceQuery.data?.data.groupBalance ?? 0;
  const cost = reward.cost ?? 0;
  const remainingBalance = groupBalance === undefined ? undefined : groupBalance - cost;

  const redeemMutation = useRedeemReward({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        void queryClient.invalidateQueries({ queryKey: getGetLeavePreviewQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetBalanceQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetMovementsQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetLeaderboardQueryKey(groupId) });
        dialogRef.current?.close();
      },
    },
  });

  const canConfirm = !balanceQuery.isLoading && !redeemMutation.isPending;

  useEffect(() => {
    dialogRef.current?.showModal();
  }, []);

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!canConfirm || reward.id === undefined) return;

    redeemMutation.mutate({ groupId, rewardId: reward.id });
  };

  return (
    <dialog
      ref={dialogRef}
      className={styles.dialog}
      onClose={onClose}
      onClick={(event) => {
        if (event.target === event.currentTarget) event.currentTarget.close();
      }}
    >
      <form className={styles.dialogContent} onSubmit={handleSubmit}>
        <h2 className={styles.dialogTitle}>Redeem "{reward.name}"</h2>

        <dl className={styles.summary}>
          <dt>Cost</dt>
          <dd>{cost} pts</dd>
          <dt>Your balance</dt>
          <dd>{balanceQuery.isLoading ? "…" : `${groupBalance} pts`}</dd>
          <dt>Remaining balance</dt>
          <dd>{balanceQuery.isLoading ? "…" : `${remainingBalance} pts`}</dd>
        </dl>

        {redeemMutation.isError && (
          <p className={styles.leaveError} role="alert">
            {getApiErrorMessage(redeemMutation.error)}
          </p>
        )}

        <div className={styles.dialogActions}>
          <button className={styles.dialogCancel} type="button" onClick={() => dialogRef.current?.close()}>
            Cancel
          </button>
          <button
            className={styles.dialogConfirm}
            type="submit"
            disabled={!canConfirm}
            aria-label="Confirm redeeming reward"
          >
            Redeem
          </button>
        </div>
      </form>
    </dialog>
  );
};
