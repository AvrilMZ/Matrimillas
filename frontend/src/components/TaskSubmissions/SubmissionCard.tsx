import type { TaskSubmissionDTO } from "@/api/schemas";

import { SubmissionReviewForm } from "./SubmissionReviewForm";
import styles from "./TaskSubmissions.module.css";

type SubmissionCardProps = {
  submission: TaskSubmissionDTO;
  canReview: boolean;
  onReview: (submissionId: number, values: { result: "APPROVED" | "REJECTED"; comment: string }) => void;
  isReviewing: boolean;
};

export const SubmissionCard = ({ submission, canReview, onReview, isReviewing }: SubmissionCardProps) => {
  const submissionId = submission.id;

  return (
    <article className={styles.card}>
      <header className={styles.cardHeader}>
        <div>
          <p className={styles.cardEyebrow}>Submission</p>
          <h2 className={styles.cardTitle}>#{submissionId}</h2>
        </div>
        <span className={styles.statusPill} data-status={submission.status}>
          {submission.status}
        </span>
      </header>
      <dl className={styles.details}>
        <div>
          <dt>Submitted by</dt>
          <dd>{submission.submittedByUsername}</dd>
        </div>
        <div>
          <dt>Evidence</dt>
          <dd>{submission.evidence?.type ?? "None"}</dd>
        </div>
        <div>
          <dt>Created</dt>
          <dd>{submission.createdAt ? new Date(submission.createdAt).toLocaleString() : "Unknown"}</dd>
        </div>
      </dl>
      {submission.evidence?.url && (
        <a className={styles.evidenceLink} href={submission.evidence.url} target="_blank" rel="noreferrer">
          Open evidence
        </a>
      )}
      {submission.comment && (
        <p className={styles.comment}>
          <strong>Comment</strong>
          {submission.comment}
        </p>
      )}

      {canReview && submissionId !== undefined && (
        <div className={styles.review}>
          <h3>Review submission</h3>
          <SubmissionReviewForm onSubmit={(values) => onReview(submissionId, values)} isSubmitting={isReviewing} />
        </div>
      )}
    </article>
  );
};
