import { useQueryClient } from "@tanstack/react-query";
import { useLocation, useParams } from "wouter";

import {
  getGetGroupsQueryKey,
  getGetInvitationDetailsQueryKey,
  useAcceptInvitation,
  useGetInvitationDetails,
} from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupInvitationStatus.module.css";

export const GroupInvitationStatus = () => {
  const [, navigate] = useLocation();
  const { token } = useParams();
  const queryClient = useQueryClient();

  const invitationQuery = useGetInvitationDetails(token ?? "", {
    fetcher: orvalFetcher,
    query: {
      enabled: Boolean(token),
      retry: false,
    },
  });

  const acceptMutation = useAcceptInvitation({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: async () => {
        if (token) {
          queryClient.removeQueries({
            queryKey: getGetInvitationDetailsQueryKey(token),
            exact: true,
          });
        }

        await queryClient.invalidateQueries({
          queryKey: getGetGroupsQueryKey(),
        });

        navigate("/");
      },
    },
  });

  const handleCancel = () => {
    navigate("/");
  };

  const handleAccept = () => {
    if (!token || acceptMutation.isPending) return;

    acceptMutation.mutate({ token });
  };

  if (!token) {
    return (
      <CommonLayout>
        <main className={styles.container}>
          <section className={styles.dialog} role="alert">
            <h1 className={styles.title}>Invalid invitation</h1>
            <p className={styles.description}>The invitation link is invalid.</p>
            <div className={styles.actions}>
              <button className={styles.secondaryButton} onClick={handleCancel}>
                Cancel
              </button>
            </div>
          </section>
        </main>
      </CommonLayout>
    );
  }

  if (invitationQuery.isPending) {
    return (
      <CommonLayout>
        <main className={styles.container}>
          <p className={styles.status}>Loading invitation...</p>
        </main>
      </CommonLayout>
    );
  }

  if (invitationQuery.isError) {
    const error = invitationQuery.error as { status?: number; info?: { detail?: string } };
    const status = error.status;
    const detail = error.info?.detail;

    const message =
      status === 410
        ? "This invitation has expired or has already been accepted."
        : status === 404
          ? "This invitation could not be found."
          : status === 409 && detail
            ? detail
            : status === 409
              ? "This group has been dissolved."
              : "The invitation could not be loaded. Please try again later.";

    return (
      <CommonLayout>
        <main className={styles.container}>
          <section className={styles.dialog} role="alert">
            <h1 className={styles.title}>Invitation unavailable</h1>
            <p className={styles.description}>{message}</p>
            <div className={styles.actions}>
              <button className={styles.secondaryButton} onClick={handleCancel}>
                Cancel
              </button>
            </div>
          </section>
        </main>
      </CommonLayout>
    );
  }

  const invitation = invitationQuery.data.data;

  return (
    <CommonLayout>
      <main className={styles.container}>
        <section className={styles.dialog} role="dialog" aria-modal="true" aria-labelledby="invitation-title">
          <p className={styles.eyebrow}>Group invitation</p>

          <h1 id="invitation-title" className={styles.title}>
            Join {invitation.groupName}?
          </h1>

          <p className={styles.description}>You have been invited to join this group.</p>

          <div className={styles.details}>
            <div className={styles.detailItem}>
              <span className={styles.label}>Group</span>
              <span className={styles.value}>{invitation.groupName}</span>
            </div>

            <div className={styles.detailItem}>
              <span className={styles.label}>Invited by</span>
              <span className={styles.value}>{invitation.inviterUsername}</span>
            </div>
          </div>

          {acceptMutation.isError && (
            <p className={styles.error} role="alert">
              {(() => {
                const err = acceptMutation.error as { status?: number; info?: { detail?: string } };
                if (err.status === 409 && err.info?.detail) return err.info.detail;
                if (err.status === 409) return "This invitation cannot be accepted because the group has been dissolved.";
                return "The invitation could not be accepted. Please try again.";
              })()}
            </p>
          )}

          <div className={styles.actions}>
            <button className={styles.primaryButton} onClick={handleAccept} disabled={acceptMutation.isPending}>
              {acceptMutation.isPending ? "Accepting..." : "Accept"}
            </button>

            <button className={styles.secondaryButton} onClick={handleCancel} disabled={acceptMutation.isPending}>
              Cancel
            </button>
          </div>
        </section>
      </main>
    </CommonLayout>
  );
};
