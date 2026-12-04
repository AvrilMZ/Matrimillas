import { useParams } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { GroupMembers } from "@/components/GroupMembers/GroupMembers";

import styles from "./GroupMembersScreen.module.css";

export const GroupMembersScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Members</p>
        <h1 className={styles.title}>Members</h1>
        <p className={styles.description}>Manage the roles and responsibilities of the people in this group.</p>
        <GroupMembers groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
