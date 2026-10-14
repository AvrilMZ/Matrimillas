import { useParams } from "wouter";

import { GroupMembers } from "@/components/GroupMembers/GroupMembers";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";

import styles from "./GroupMembersScreen.module.css";

export const GroupMembersScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Group settings</p>
        <h1 className={styles.title}>Group members</h1>
        <p className={styles.description}>Manage the roles and responsibilities of the people in this group.</p>
        <GroupMembers groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};