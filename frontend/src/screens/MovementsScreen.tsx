import { useParams } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { PointMovements } from "@/components/PointMovements/PointMovements";

import styles from "./GroupMembersScreen.module.css";

export const MovementsScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Points</p>
        <h1 className={styles.title}>Movements</h1>
        <p className={styles.description}>Check your point movement history in this group.</p>
        <PointMovements groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
