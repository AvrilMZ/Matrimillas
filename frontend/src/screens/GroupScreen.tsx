import { useLocation, useParams } from "wouter";

import { useGetGroupById, useGetMembers, useGetUser } from "@/api/model";
import { ActivityList } from "@/components/ActivityList/ActivityList";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GroupScreen.module.css";

export const GroupScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();

  const groupQuery = useGetGroupById(Number(id), { fetcher: orvalFetcher });
  const groupMembers = useGetMembers(Number(id), { fetcher: orvalFetcher });
  const user = useGetUser({fetcher: orvalFetcher});

  const isAdmin = groupMembers.data?.data.find(member => member.username == user.data?.data.username && member.role == "ADMIN")

  return (
    <CommonLayout>
      <main className={styles.container}>
        {groupQuery.isPending && <p className={styles.status}>Loading...</p>}
        {groupQuery.isError && <GroupAccessError error={groupQuery.error} />}
      {groupQuery.data && (
        <>
          <header className={styles.header}>
            <div>
              <p className={styles.eyebrow}>Group</p>
              <h1 className={styles.title}>{groupQuery.data.data.name}</h1>
            </div>
            <div className={styles.actions}>
              { isAdmin &&  
                <button className={styles.secondaryButton} onClick={() => navigate(`/groups/${id}/config`)}>
                  Group config
                </button>  
              }
              { isAdmin &&
                <button className={styles.secondaryButton} onClick={() => navigate(`/groups/${id}/invitations`)}>
                  Invite members
                </button>
              }
              <button className={styles.secondaryButton} onClick={() => navigate(`/groups/${id}/members`)}>
                Group members
              </button>
              <button className={styles.primaryButton} onClick={() => navigate(`/groups/${id}/activities/new`)}>
                New activity
              </button>
            </div>
          </header>
          <h2 className={styles.sectionTitle}>Activities</h2>
          <ActivityList groupId={Number(id)} />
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
