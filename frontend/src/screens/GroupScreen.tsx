import { useLocation, useParams } from "wouter";

import { useGetGroupById, useGetMembers, useGetUser } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { TaskList } from "@/components/TaskList/TaskList";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupScreen.module.css";

export const GroupScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();

  const groupQuery = useGetGroupById(Number(id), { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const membersQuery = useGetMembers(Number(id), { fetcher: orvalFetcher });

  const currentUsername = userQuery.data?.data.username;
  const currentMember = membersQuery.data?.data.find((member) => member.username === currentUsername);
  const missingApprovals = currentMember?.approvalsMissingToExitReview ?? 0;

  return (
    <CommonLayout>
      <main className={styles.container}>
        {groupQuery.isPending && <p className={styles.status}>Loading...</p>}
        {groupQuery.isError && <GroupAccessError error={groupQuery.error} />}
        {groupQuery.data && (
          <>
            <header className={styles.header}>
              <h1 className={styles.title}>Tasks</h1>
              <button className={styles.primaryButton} onClick={() => navigate(`/groups/${id}/tasks/new`)}>
                New task
              </button>
            </header>
            {currentMember?.underReview && (
              <p className={styles.underReviewBanner} role="status">
                <strong>Your submissions are under review.</strong> You need {missingApprovals} more approved{" "}
                {missingApprovals === 1 ? "delivery" : "deliveries"} to return to the normal approval flow.
              </p>
            )}
            <TaskList groupId={Number(id)} />
          </>
        )}
      </main>
    </CommonLayout>
  );
};

function GroupAccessError({ error }: { error: { status?: number } }) {
  if (error.status === 403 || error.status === 404) {
    return <p className={styles.error}>This group was not found or is not part of your groups.</p>;
  }

  return <p className={styles.error}>We could not load this group. Please try again later.</p>;
}
