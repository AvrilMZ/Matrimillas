import type { TaskSubmissionDTO } from "@/api/schemas";

import { SubmissionCard } from "./SubmissionCard";
import styles from "./TaskSubmissions.module.css";

type TaskSubmissionsProps = {
  submissions: TaskSubmissionDTO[];
  canReview: (submission: TaskSubmissionDTO) => boolean;
  onReview: (submissionId: number, values: { result: "APPROVED" | "REJECTED"; comment: string }) => void;
  reviewingSubmissionId?: number;
};

export const TaskSubmissions = ({
  submissions,
  canReview,
  onReview,
  reviewingSubmissionId,
}: TaskSubmissionsProps) => {
  if (submissions.length === 0) return <p className={styles.empty}>No submissions yet.</p>;

  return (
    <section className={styles.container}>
      <p className={styles.eyebrow}>Task review</p>
      <h1 className={styles.title}>Task submissions</h1>
      <div className={styles.list}>
      {submissions.map((submission) => (
        <SubmissionCard
          key={submission.id}
          submission={submission}
          canReview={canReview(submission)}
          onReview={onReview}
          isReviewing={submission.id === reviewingSubmissionId}
        />
      ))}
      </div>
    </section>
  );
};