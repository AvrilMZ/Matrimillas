import { useParams } from "wouter";

import { BonusRules } from "@/components/BonusRules/BonusRules";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";

import styles from "./BonusRulesScreen.module.css";

export const BonusRulesScreen = () => {
  const { id } = useParams();

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Group</p>
        <h1 className={styles.title}>Bonus rules</h1>
        <p className={styles.description}>Extra points your group can earn depending on when a task is submitted.</p>
        <BonusRules groupId={Number(id)} />
      </main>
    </CommonLayout>
  );
};
