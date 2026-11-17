import { useQueryClient } from "@tanstack/react-query";
import { type FormEvent, useRef, useState } from "react";
import { useLocation } from "wouter";

import {
  getGetGroupsQueryKey,
  getGetLeaderboardQueryKey,
  getGetLeavePreviewQueryKey,
  getGetMembersQueryKey,
  getGetUserQueryKey,
  useGetGroupById,
  useGetLeavePreview,
  useLeaveGroup,
} from "@/api/model";
import { GroupMemberDTO } from "@/api/schemas";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupMembers.module.css";

type LeaveGroupDialogProps = {
  groupId: number;
  currentUsername: string;
  currentUserBalance: number;
  isAdmin: boolean;
  members: GroupMemberDTO[];
};

export const LeaveGroupDialog = ({
  groupId,
  currentUsername,
  currentUserBalance,
  isAdmin,
  members,
}: LeaveGroupDialogProps) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const [newOwnerUsername, setNewOwnerUsername] = useState("");
  const queryClient = useQueryClient();
  const [, navigate] = useLocation();
  const groupQuery = useGetGroupById(groupId, { fetcher: orvalFetcher });
  const previewQuery = useGetLeavePreview(groupId, { fetcher: orvalFetcher });

  const groupBalance = previewQuery.data?.data.groupBalance ?? 0;

  const leaveMutation = useLeaveGroup({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        dialogRef.current?.close();
        void queryClient.invalidateQueries({ queryKey: getGetGroupsQueryKey() });
        void queryClient.invalidateQueries({ queryKey: getGetUserQueryKey() });
        void queryClient.invalidateQueries({ queryKey: getGetMembersQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetLeaderboardQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetLeavePreviewQueryKey(groupId) });
        navigate("/");
      },
    },
  });

  const isSoleMember = members.length <= 1;
  const otherMembers = members.filter((member) => member.username !== undefined && member.username !== currentUsername);
  const requiresNewOwner = isAdmin && !isSoleMember && otherMembers.length > 0;
  const hasNegativeBalance = !isSoleMember && (currentUserBalance < 0 || groupBalance < 0);
  const canConfirm =
    !previewQuery.isLoading &&
    !hasNegativeBalance &&
    !leaveMutation.isPending &&
    (!requiresNewOwner || newOwnerUsername !== "");

  const openDialog = () => {
    leaveMutation.reset();
    setNewOwnerUsername("");
    void previewQuery.refetch();
    dialogRef.current?.showModal();
  };

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!canConfirm) return;

    leaveMutation.mutate({
      groupId,
      params: newOwnerUsername ? { newOwnerUsername } : undefined,
    });
  };

  return (
    <>
      <button className={styles.leaveGroupButton} type="button" onClick={openDialog}>
        Leave group
      </button>

      <dialog
        ref={dialogRef}
        className={styles.leaveDialog}
        onClick={(event) => {
          if (event.target === event.currentTarget) event.currentTarget.close();
        }}
      >
        <form className={styles.leaveForm} onSubmit={handleSubmit}>
          <h2 className={styles.leaveTitle}>Leave {groupQuery.data?.data.name ?? "this group"}?</h2>

          {isSoleMember ? (
            <p className={styles.leaveMessage}>
              You are the only member of this group. Leaving will dissolve the group. Group balances will be settled and debts will be canceled.
            </p>
          ) : (
            <p className={styles.leaveMessage}>
              {groupBalance > 0
                ? `You will lose ${groupBalance} points from this group.`
                : "You won't lose any points from this group."}
            </p>
          )}

          {hasNegativeBalance && (
            <p className={styles.leaveWarning}>You cannot leave while your balance is negative.</p>
          )}

          {requiresNewOwner && (
            <label className={styles.leaveLabel}>
              New owner
              <select
                className={styles.leaveSelect}
                value={newOwnerUsername}
                onChange={(event) => setNewOwnerUsername(event.target.value)}
                required
              >
                <option value="">Select a member</option>
                {otherMembers.map((member) => (
                  <option key={member.username} value={member.username}>
                    {member.username}
                  </option>
                ))}
              </select>
            </label>
          )}

          {leaveMutation.isError && (
            <p className={styles.leaveError} role="alert">
              {getApiErrorMessage(leaveMutation.error)}
            </p>
          )}

          <div className={styles.leaveActions}>
            <button className={styles.leaveCancel} type="button" onClick={() => dialogRef.current?.close()}>
              Cancel
            </button>
            <button
              className={styles.leaveConfirm}
              type="submit"
              disabled={!canConfirm}
              aria-label="Confirm leaving group"
            >
              Leave group
            </button>
          </div>
        </form>
      </dialog>
    </>
  );
};
