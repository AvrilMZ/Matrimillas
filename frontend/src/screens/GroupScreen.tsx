import { useLocation, useParams } from "wouter";

import { useGetGroupById } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { TaskList } from "@/components/TaskList/TaskList";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupScreen.module.css";

export const GroupScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();

  const groupQuery = useGetGroupById(Number(id), { fetcher: orvalFetcher });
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
