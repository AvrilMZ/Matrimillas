import { useQueryClient } from "@tanstack/react-query";
import { type FormEvent, useEffect, useRef, useState } from "react";

import {
  getGetLeaderboardQueryKey,
  getGetMembersQueryKey,
  useKickMember,
} from "@/api/model";
import { GroupMemberDTO } from "@/api/schemas";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupMembers.module.css";

type KickMemberDialogProps = {
  groupId: number;
  members: GroupMemberDTO[];
  onKicked?: () => void;
  open: boolean;
  onClose: () => void;
};

export const KickMemberDialog = ({
  groupId,
  members,
  onKicked,
  open,
  onClose,
}: KickMemberDialogProps) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const [selectedUsername, setSelectedUsername] = useState("");
  const queryClient = useQueryClient();

  const kickMutation = useKickMember({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        dialogRef.current?.close();
        void queryClient.invalidateQueries({ queryKey: getGetMembersQueryKey(groupId) });
        void queryClient.invalidateQueries({ queryKey: getGetLeaderboardQueryKey(groupId) });
        void onKicked?.();
      },
    },
  });

  const resetRef = useRef(kickMutation.reset);
  resetRef.current = kickMutation.reset;

  useEffect(() => {
    const dialog = dialogRef.current;
    if (!dialog) return;

    if (open) {
      resetRef.current();
      setSelectedUsername("");
      if (typeof dialog.showModal === "function") {
        if (!dialog.open) {
          dialog.showModal();
        }
      } else {
        dialog.setAttribute("open", "");
      }
    } else {
      if (typeof dialog.close === "function") {
        if (dialog.open) {
          dialog.close();
        }
      } else {
        dialog.removeAttribute("open");
      }
    }
  }, [open]);

  const handleClose = () => {
    onClose();
  };

  const handleSubmit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();

    if (!selectedUsername) return;

    kickMutation.mutate({
      groupId,
      username: selectedUsername,
    });
  };

  const canConfirm = selectedUsername !== "" && !kickMutation.isPending;

  return (
    <dialog
      ref={dialogRef}
      className={styles.leaveDialog}
      onClose={handleClose}
      onClick={(event) => {
        if (event.target === event.currentTarget) {
          if (typeof dialogRef.current?.close === "function") {
            dialogRef.current.close();
          } else {
            handleClose();
          }
        }
      }}
    >
      <form className={styles.leaveForm} onSubmit={handleSubmit} data-testid="kick-form">
        <h2 className={styles.leaveTitle}>Kick a member from this group?</h2>

        <label className={styles.leaveLabel}>
          Member
          <select
            className={styles.leaveSelect}
            value={selectedUsername}
            onChange={(event) => setSelectedUsername(event.target.value)}
            required
          >
            <option value="">Select a member</option>
            {members.map((member) => (
              <option key={member.username} value={member.username ?? ""}>
                {member.username}
              </option>
            ))}
          </select>
        </label>

        <p className={styles.leaveMessage}>
          The selected member will lose access to the group and their points in it. You can invite them again,
          but they won't get those points back.
        </p>

        {kickMutation.isError && (
          <p className={styles.leaveError} role="alert">
            {getApiErrorMessage(kickMutation.error)}
          </p>
        )}

        <div className={styles.leaveActions}>
          <button className={styles.leaveCancel} type="button" onClick={handleClose}>
            Cancel
          </button>
          <button
            className={styles.leaveConfirm}
            type="submit"
            disabled={!canConfirm}
            aria-label="Confirm kicking member"
          >
            Kick member
          </button>
        </div>
      </form>
    </dialog>
  );
};
