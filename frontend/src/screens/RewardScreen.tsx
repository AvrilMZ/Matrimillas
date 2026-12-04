import { useParams } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Rewards } from "@/components/Rewards/Rewards";

import styles from "./RewardScreen.module.css";

export const RewardScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Group</p>
        <h1 className={styles.title}>Rewards</h1>
        <p className={styles.description}>Rewards that group members can obtain by redeeming their points.</p>
        <Rewards groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
