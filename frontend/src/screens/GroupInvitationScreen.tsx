
import { useState } from "react";
import { useLocation, useParams } from "wouter";

import {
    useGetMembers,
    useGetUser,
    useInvite,
} from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupInvitationScreen.module.css";

export const GroupInvitationScreen = () => {
    const [, navigate] = useLocation();
    const { id } = useParams();
    const groupId = Number(id);

    const [recipientName, setRecipientName] = useState("");

    const groupMembers = useGetMembers(groupId, {
        fetcher: orvalFetcher,
    });

    const user = useGetUser({
        fetcher: orvalFetcher,
    });

    const inviteMutation = useInvite({
        fetcher: orvalFetcher,
    });

    const isAdmin = groupMembers.data?.data.find(
        (member) =>
            member.username === user.data?.data.username &&
            member.role === "ADMIN",
    );

    const handleInvite = () => {
        const recipient = recipientName.trim();

        if (!recipient || inviteMutation.isPending) return;

        inviteMutation.mutate(
            {
                groupId,
                data: { recipientName: recipient },
            },
            {
                onSuccess: () => setRecipientName(""),
            },
        );
    };

    if (!Number.isInteger(groupId) || groupId <= 0) {
        return (
            <CommonLayout>
                <main className={styles.container}>
                    <p className={styles.error}>
                        Invalid group identifier.
                    </p>
                </main>
            </CommonLayout>
        );
    }

    return (
        <CommonLayout>
            <main className={styles.container}>
                <header className={styles.header}>
                    <div>
                        <p className={styles.eyebrow}>Group</p>
                        <h1 className={styles.title}>Invite members</h1>
                    </div>

                    <button
                        className={styles.cancelButton}
                        type="button"
                        onClick={() => navigate(`/groups/${id}`)}
                    >
                        Cancel
                    </button>
                </header>

                {(groupMembers.isPending || user.isPending) && (
                    <p className={styles.status}>Loading...</p>
                )}

                {(groupMembers.isError || user.isError) && (
                    <p className={styles.error} role="alert">
                        We could not verify your group permissions.
                        Please try again later.
                    </p>
                )}

                {groupMembers.data && user.data && !isAdmin && (
                    <p className={styles.error} role="alert">
                        You do not have permission to invite members to this group.
                    </p>
                )}

                {groupMembers.data && user.data && isAdmin && (
                    <section className={styles.formSection}>
                        <h2 className={styles.sectionTitle}>
                            New invitation
                        </h2>

                        <form
                            onSubmit={(event) => {
                                event.preventDefault();
                                handleInvite();
                            }}
                        >
                            <label htmlFor="recipientName">
                                Username or email:
                            </label>

                            <div>
                                <input
                                    id="recipientName"
                                    name="recipientName"
                                    type="text"
                                    autoComplete="off"
                                    value={recipientName}
                                    onChange={(event) =>
                                        setRecipientName(event.target.value)
                                    }
                                    placeholder="Username or email@example.com"
                                    required
                                    disabled={inviteMutation.isPending}
                                />
                            </div>

                            <button
                                type="submit"
                                disabled={
                                    !recipientName.trim() ||
                                    inviteMutation.isPending
                                }
                            >
                                {inviteMutation.isPending
                                    ? "Sending..."
                                    : "Send invitation"}
                            </button>
                        </form>

                        {inviteMutation.isSuccess && (
                            <p className={styles.success} role="status">
                                The invitation request was processed successfully.
                            </p>
                        )}

                        {inviteMutation.isError && (
                            <p className={styles.error} role="alert">
                                {getInviteErrorMessage(inviteMutation.error)}
                            </p>
                        )}
                    </section>
                )}
            </main>
        </CommonLayout>
    );
};

function getInviteErrorMessage(error: {
    status?: number;
    info?: unknown;
}): string {
    if (error.status === 403) {
        return "You do not have permission to invite members.";
    }

    if (error.status === 404) {
        return "The group or user could not be found.";
    }

    if (error.status === 409) {
        return "The user is already a group member or has a pending invitation.";
    }

    if (
        error.info &&
        typeof error.info === "object" &&
        "title" in error.info
    ) {
        return String(error.info.title);
    }

    return "The invitation could not be sent. Please try again.";
}
