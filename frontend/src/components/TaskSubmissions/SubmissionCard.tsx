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
      <h2 className={styles.cardTitle}>Submission {submissionId}</h2>
      <p><strong>Submitted by:</strong> {submission.submittedByUsername}</p>
      <p><strong>Status:</strong> {submission.status}</p>
      <p><strong>Evidence:</strong> {submission.evidence?.type} - {submission.evidence?.url}</p>
      {submission.comment && <p><strong>Comment:</strong> {submission.comment}</p>}
      <p><strong>Created:</strong> {submission.createdAt ? new Date(submission.createdAt).toLocaleString() : "Unknown"}</p>

      {canReview && submissionId !== undefined && (
        <div className={styles.review}>
          <h3>Review submission</h3>
          <SubmissionReviewForm
            onSubmit={(values) => onReview(submissionId, values)}
            isSubmitting={isReviewing}
          />
        </div>
      )}
    </article>
  );
};