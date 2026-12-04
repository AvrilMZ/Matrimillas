import { useParams } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { PointTransfers } from "@/components/PointTransfers/PointTransfers";

import styles from "./GroupMembersScreen.module.css";

export const TransfersScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Points</p>
        <h1 className={styles.title}>Transfers</h1>
        <p className={styles.description}>Send points to other members and check the group's transfer history.</p>
        <PointTransfers groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
