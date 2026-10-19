import type { TaskSubmissionDTO } from "@/api/schemas";

import { SubmissionCard } from "./SubmissionCard";
import styles from "./TaskSubmissions.module.css";

type TaskSubmissionsProps = {
  submissions: TaskSubmissionDTO[];
  onBack: () => void;
  canReview: (submission: TaskSubmissionDTO) => boolean;
  onReview: (submissionId: number, values: { result: "APPROVED" | "REJECTED"; comment: string }) => void;
  reviewingSubmissionId?: number;
};

export const TaskSubmissions = ({
  submissions,
  onBack,
  canReview,
  onReview,
  reviewingSubmissionId,
}: TaskSubmissionsProps) => {
  return (
    <section className={styles.container}>
      <header className={styles.header}>
        <div>
          <p className={styles.eyebrow}>Task review</p>
          <h1 className={styles.title}>Task submissions</h1>
          <p className={styles.description}>Review member submissions and track their current status.</p>
        </div>
        <div className={styles.headerActions}>
          <span className={styles.count}>
            {submissions.length} {submissions.length === 1 ? "submission" : "submissions"}
          </span>
          <button className={styles.backButton} type="button" onClick={onBack}>
            Back to task
          </button>
        </div>
      </header>
      {submissions.length === 0 ? (
        <p className={styles.empty}>No submissions yet.</p>
      ) : (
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
      )}
    </section>
  );
};
