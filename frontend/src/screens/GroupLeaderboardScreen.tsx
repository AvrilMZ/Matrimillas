import { useParams } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Leaderboard } from "@/components/Leaderboard/Leaderboard";

import styles from "./GroupMembersScreen.module.css";

export const GroupLeaderboardScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Points</p>
        <h1 className={styles.title}>Leaderboard</h1>
        <p className={styles.description}>See who is leading this group by completed task points.</p>
        <Leaderboard groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
