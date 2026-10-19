
import { useLocation, useParams } from "wouter";

import { useGetInvitationDetails } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupInvitationStatus.module.css";

export const GroupInvitationStatus = () => {
    const [, navigate] = useLocation();
    const { token } = useParams();

    const invitationQuery = useGetInvitationDetails(token ?? "", {
        fetcher: orvalFetcher,
        query: {
            enabled: Boolean(token),
        },
    });

    const handleCancel = () => {
        navigate("/");
    };

    if (!token) {
        return (
            <CommonLayout>
                <main className={styles.container}>
                    <p className={styles.error} role="alert">
                        The invitation link is invalid.
                    </p>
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
        const status = invitationQuery.error.status;

        return (
            <CommonLayout>
                <main className={styles.container}>
                    <section className={styles.dialog} role="alert">
                        <h1 className={styles.title}>Invitation unavailable</h1>

                        <p className={styles.description}>
                            {status === 410
                                ? "This invitation has expired or has already been accepted."
                                : status === 404
                                    ? "This invitation could not be found."
                                    : "We could not load the invitation. Please try again later."}
                        </p>

                        <button
                            className={styles.secondaryButton}
                            type="button"
                            onClick={handleCancel}
                        >
                            Cancel
                        </button>
                    </section>
                </main>
            </CommonLayout>
        );
    }

    const invitation = invitationQuery.data.data;

    return (
        <CommonLayout>
            <main className={styles.container}>
                <section
                    className={styles.dialog}
                    role="dialog"
                    aria-modal="true"
                    aria-labelledby="invitation-title"
                    aria-describedby="invitation-description"
                >
                    <p className={styles.eyebrow}>Group invitation</p>

                    <h1 id="invitation-title" className={styles.title}>
                        You have been invited!
                    </h1>

                    <p
                        id="invitation-description"
                        className={styles.description}
                    >
                        You have been invited to join the following group.
                    </p>

                    <div className={styles.details}>
                        <div className={styles.detailItem}>
                            <span className={styles.label}>Group</span>
                            <span className={styles.value}>
                {invitation.groupName}
              </span>
                        </div>

                        <div className={styles.detailItem}>
                            <span className={styles.label}>Administrator</span>
                            <span className={styles.value}>
                {invitation.inviterUsername}
              </span>
                        </div>
                    </div>

                    <div className={styles.actions}>
                        <button
                            className={styles.primaryButton}
                            type="button"
                            onClick={() => {
                                // Invitation acceptance will be implemented
                                // as part of acceptance criterion 2.
                            }}
                        >
                            Accept
                        </button>

                        <button
                            className={styles.secondaryButton}
                            type="button"
                            onClick={handleCancel}
                        >
                            Cancel
                        </button>
                    </div>
                </section>
            </main>
        </CommonLayout>
    );
};
