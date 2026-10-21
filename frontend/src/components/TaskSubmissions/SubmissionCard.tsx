import { useEffect, useState } from "react";
import { useLocation, useParams } from "wouter";

import { useGetEvidence, useGetUser } from "@/api/model";
import type { TaskSubmissionDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

import { SubmissionReviewForm } from "./SubmissionReviewForm";
import styles from "./TaskSubmissions.module.css";

type SubmissionCardProps = {
  submission: TaskSubmissionDTO;
  canReview: boolean;
  onReview: (submissionId: number, values: { result: "APPROVED" | "REJECTED"; comment: string }) => void;
  isReviewing: boolean;
};

// The backend returns an origin-relative path without the servlet context path,
// e.g. "/submissions/7/evidence/<uuid>.png". The evidence endpoint needs the id and
// the file name, so they are parsed out and the URL is rebuilt from baseApiUrl.
const EVIDENCE_PATH_PATTERN = /\/submissions\/(\d+)\/evidence\/([^/]+)$/;

const parseEvidenceUrl = (evidenceUrl: string) => {
  const path = EVIDENCE_PATH_PATTERN.exec(evidenceUrl);
  if (!path) return null;
  return { submissionId: Number(path[1]), fileName: decodeURIComponent(path[2]) };
};

const EvidenceLink = ({ evidenceUrl }: { evidenceUrl: string }) => {
  const evidence = parseEvidenceUrl(evidenceUrl);
  const evidenceQuery = useGetEvidence(evidence?.submissionId ?? 0, evidence?.fileName ?? "", {
    fetcher: orvalFetcher,
    query: { enabled: evidence !== null },
  });

  const blob = evidenceQuery.data?.data;
  const [objectUrl, setObjectUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!blob) return;
    const url = URL.createObjectURL(blob);
    setObjectUrl(url);
    return () => {
      URL.revokeObjectURL(url);
      setObjectUrl(null);
    };
  }, [blob]);

  if (evidenceQuery.isError) {
    return <span className={styles.evidenceError}>Evidence unavailable</span>;
  }

  if (!objectUrl) {
    return <span className={styles.evidenceLoading}>Loading evidence…</span>;
  }

  return (
    <a className={styles.evidenceLink} href={objectUrl} download={evidence?.fileName} target="_blank" rel="noreferrer">
      Download evidence
    </a>
  );
};

export const SubmissionCard = ({ submission, canReview, onReview, isReviewing }: SubmissionCardProps) => {
  const [, navigate] = useLocation();
  const { id, taskId } = useParams();
  const groupId = Number(id);

  const submissionId = submission.id;
  const isAppeal = submission.appealOfId != null;
  const isFinalRejection = isAppeal && submission.status === "REJECTED";

  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const currentUsername = userQuery.data?.data.username;

  const canAppeal = Boolean(submission.submittedByUsername === currentUsername && submission.canBeAppealed);

  const handleAppeal = (submissionId: number) =>
    navigate(`/groups/${groupId}/tasks/${taskId}/submissions/${submissionId}/appeal`);

  return (
    <article className={styles.card}>
      <header className={styles.cardHeader}>
        <div>
          <p className={styles.cardEyebrow}>{!isAppeal ? `Submission` : `Appeal of #${submission.appealOfId}`}</p>
          <h2 className={styles.cardTitle}>#{submissionId}</h2>
        </div>
        <span className={styles.statusPill} data-status={submission.status}>
          {!isFinalRejection ? `${submission.status}` : `${submission.status} [FINAL]`}
        </span>
      </header>
      <dl className={styles.details}>
        <div>
          <dt>Submitted by</dt>
          <dd>{submission.submittedByUsername}</dd>
        </div>
        <div>
          <dt>Evidence</dt>
          <dd>{submission.evidenceUrl ? "Attached file" : "None"}</dd>
        </div>
        <div>
          <dt>Created</dt>
          <dd>{submission.createdAt ? new Date(submission.createdAt).toLocaleString() : "Unknown"}</dd>
        </div>
      </dl>
      {submission.evidenceUrl && <EvidenceLink evidenceUrl={submission.evidenceUrl} />}
      {submission.comment && (
        <p className={styles.comment}>
          <strong>Comment</strong>
          {submission.comment}
        </p>
      )}
      {canAppeal && submissionId !== undefined && (
        <button className={styles.secondaryButton} type="button" onClick={() => handleAppeal(submissionId)}>
          Request re-review
        </button>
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
