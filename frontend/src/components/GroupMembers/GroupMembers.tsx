import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";

import { getGetMembersQueryKey, useChangeMemberRole, useGetMembers, useGetUser } from "@/api/model";
import { QueryBoundary } from "@/components/QueryBoundary/QueryBoundary";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupMembers.module.css";
import { KickMemberDialog } from "./KickMemberDialog";
import { LeaveGroupDialog } from "./LeaveGroupDialog";

type GroupMembersProps = {
  groupId: number;
};

export const GroupMembers = ({ groupId }: GroupMembersProps) => {
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const queryClient = useQueryClient();
  const roleMutation = useChangeMemberRole({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        queryClient.invalidateQueries({ queryKey: getGetMembersQueryKey(groupId) });
      },
    },
  });
  const currentUsername = userQuery.data?.data.username;
  const [kickDialogOpen, setKickDialogOpen] = useState(false);

  return (
    <section className={styles.container} aria-label="Group members">
      <QueryBoundary query={membersQuery}>
        {(response) => {
          const members = response.data;
          const currentMember = members.find((member) => member.username === currentUsername);
          const canChangeRoles = currentMember?.role === "ADMIN";

          if (members.length === 0) {
            return <p className={styles.emptyState}>This group has no members.</p>;
          }

          const kickableMembers = members.filter(
            (member) => member.role !== "ADMIN" && member.username !== currentUsername,
          );

          return (
            <>
              <ul className={styles.list}>
                {members.map((member) => (
                  <li className={styles.memberCard} key={member.username}>
                    <div className={styles.identity}>
                      <span className={styles.avatar} aria-hidden="true">
                        {member.username?.charAt(0).toUpperCase()}
                      </span>
                      <span className={styles.username}>{member.username}</span>
                    </div>
                    <span className={`${styles.role} ${styles[`role${member.role}`]}`}>{member.role}</span>
                    {canChangeRoles && member.role !== "ADMIN" && (
                      <select
                        className={styles.roleSelect}
                        aria-label={`Role for ${member.username}`}
                        value={member.role ?? "MEMBER"}
                        disabled={roleMutation.isPending || member.username === undefined}
                        onChange={(event) => {
                          if (member.username === undefined) return;
                          roleMutation.mutate({
                            groupId,
                            username: member.username,
                            data: { role: event.target.value as "MEMBER" | "REVIEWER" },
                          });
                        }}
                      >
                        <option value="MEMBER">Member</option>
                        <option value="REVIEWER">Reviewer</option>
                      </select>
                    )}
                  </li>
                ))}
              </ul>
              <div className={styles.groupActions}>
                {currentMember && currentMember.username && (
                  <LeaveGroupDialog
                    groupId={groupId}
                    currentUsername={currentMember.username}
                    currentUserBalance={userQuery.data?.data.balance ?? 0}
                    isAdmin={currentMember.role === "ADMIN"}
                    members={members}
                  />
                )}
                {canChangeRoles && kickableMembers.length > 0 && (
                  <>
                    <button
                      className={styles.kickMemberButton}
                      type="button"
                      onClick={() => setKickDialogOpen(true)}
                      disabled={roleMutation.isPending}
                      aria-label="Kick a member"
                    >
                      Kick member
                    </button>
                    <KickMemberDialog
                      groupId={groupId}
                      members={kickableMembers}
                      open={kickDialogOpen}
                      onClose={() => setKickDialogOpen(false)}
                      onKicked={() => setKickDialogOpen(false)}
                    />
                  </>
                )}
              </div>
            </>
          );
        }}
      </QueryBoundary>
      {roleMutation.isError && (
        <p className={styles.error} role="alert">
          {getRoleMutationErrorMessage(roleMutation.error)}
        </p>
      )}
    </section>
  );
};

function getRoleMutationErrorMessage(error: { info?: unknown }) {
  if (typeof error.info === "string") return error.info;
  if (error.info && typeof error.info === "object" && "detail" in error.info) {
    return String(error.info.detail);
  }
  return "The role could not be updated.";
}
