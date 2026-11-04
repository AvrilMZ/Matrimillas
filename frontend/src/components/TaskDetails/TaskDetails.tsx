import type { ReactNode } from "react";
import type { TaskDTO } from "@/api/schemas";

import styles from "./TaskDetails.module.css";

type TaskDetailsProps = {
  task: TaskDTO;
  titleAction?: ReactNode;
  currentUsername: string;
  members: { username?: string; role?: "ADMIN" | "REVIEWER" | "MEMBER" }[];
  canAssignOthers: boolean;
  selectedAssignee: string;
  assignmentPending: boolean;
  onJoin: () => void;
  onSelectAssignee: (username: string) => void;
  onAssignSelected: () => void;
  onBack: () => void;
  onSubmit: () => void;
  onViewSubmissions: () => void;
};

const STATUS_LABEL: Record<string, string> = {
  ACTIVE: "Active",
  COMPLETED: "Completed",
  EXPIRED: "Expired",
  DELETED: "Deleted",
};

const PRIORITY_LABEL: Record<string, string> = {
  LOW: "Low priority",
  MEDIUM: "Medium priority",
  HIGH: "High priority",
};

const APPROVAL_LABEL: Record<string, string> = {
  NO_APPROVAL_NEEDED: "No approval needed",
  ONE_REVIEWER_APPROVED: "One reviewer",
  ALL_REVIEWERS_APPROVED: "All reviewers",
};

const EVIDENCE_LABEL: Record<string, string> = {
  NONE: "None",
  IMAGE: "Image",
  VIDEO: "Video",
  DOCUMENT: "Document",
};

// dueDate llega como "2026-10-19T00:00:00.000Z": se usa solo la parte de fecha
// para que la zona horaria local no la corra al día anterior.
const getDueInfo = (iso: string) => {
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number);
  const due = new Date(y, m - 1, d);
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const days = Math.round((due.getTime() - today.getTime()) / 86_400_000);

  const date = due.toLocaleDateString("en-US", {
    weekday: "short",
    month: "short",
    day: "numeric",
    year: "numeric",
  });

  if (days < 0) return { state: "overdue", hint: "Overdue", date };
  if (days === 0) return { state: "soon", hint: "Due today", date };
  if (days === 1) return { state: "soon", hint: "Due tomorrow", date };
  if (days <= 7) return { state: "soon", hint: `Due in ${days} days`, date };
  return { state: "later", hint: `Due in ${days} days`, date };
};

export const TaskDetails = ({
  task,
  titleAction,
  currentUsername,
  members,
  canAssignOthers,
  selectedAssignee,
  assignmentPending,
  onJoin,
  onSelectAssignee,
  onAssignSelected,
  onBack,
  onSubmit,
  onViewSubmissions,
}: TaskDetailsProps) => {
  const due = getDueInfo(task.dueDate);
  const isActive = task.status === "ACTIVE";
  const hasParticipants = task.participants.length > 0;
  const isFull = task.participants.length >= task.maxParticipants;
  const isParticipant = task.participants.some((participant) => participant.username === currentUsername);
  const bonusPreview = task.bonusPreview;
  const hasActiveBonusRules = bonusPreview?.hasActiveBonusRules ?? false;
  const appliedRuleNames = bonusPreview?.appliedRuleNames ?? [];
  const baseValue = bonusPreview?.baseValue ?? task.averageValuation;
  const finalValue = bonusPreview?.finalValue ?? baseValue;
  const hasAppliedBonus = appliedRuleNames.length > 0 && finalValue !== baseValue;
  const assignableMembers = members.filter(
    (member) => member.username && !task.participants.some((participant) => participant.username === member.username),
  );

  return (
    <section className={styles.card}>
      <header className={styles.header}>
        <div className={styles.heading}>
          <p className={styles.eyebrow}>Task details</p>
          <div className={styles.titleRow}>
            <h1 className={styles.title}>{task.title}</h1>
            {titleAction}
          </div>
          <ul className={styles.pills}>
            <li className={styles.pill} data-status={task.status}>
              {STATUS_LABEL[task.status] ?? task.status}
            </li>
            <li className={styles.pill} data-priority={task.priority}>
              {PRIORITY_LABEL[task.priority] ?? task.priority}
            </li>
          </ul>
        </div>
        <button className={styles.backButton} type="button" onClick={onBack}>
          Back to group
        </button>
      </header>

      <dl className={styles.grid}>
        <div className={`${styles.tile} ${styles.dueTile}`} data-state={due.state}>
          <dt>Due date</dt>
          <dd>{due.date}</dd>
          <span className={styles.hint}>{due.hint}</span>
        </div>

        <div className={styles.tile}>
          <dt>Base value</dt>
          <dd>{baseValue} points</dd>
        </div>

        {hasActiveBonusRules ? (
          <div className={`${styles.tile} ${styles.bonusTile}`} data-boosted={hasAppliedBonus}>
            <dt>Value if submitted today</dt>
            <dd className={hasAppliedBonus ? styles.bonusValue : undefined}>{finalValue} points</dd>
            <span className={styles.hint}>
              {hasAppliedBonus
                ? "Bonus rules apply today."
                : "No bonus rules apply today. You would earn the base value."}
            </span>
          </div>
        ) : (
          <div className={styles.tile}>
            <dt>Value if submitted today</dt>
            <dd>{finalValue} points</dd>
            <span className={styles.hint}>No active bonus rules for this task.</span>
          </div>
        )}

        <div className={styles.tile}>
          <dt>Category</dt>
          <dd>{task.categoryName}</dd>
        </div>

        <div className={styles.tile}>
          <dt>Approval method</dt>
          <dd>{APPROVAL_LABEL[task.approvalMethod] ?? task.approvalMethod}</dd>
        </div>

        <div className={styles.tile}>
          <dt>Evidence required</dt>
          <dd>{task.evidenceType ? (EVIDENCE_LABEL[task.evidenceType] ?? task.evidenceType) : "None"}</dd>
        </div>

        <div className={styles.tile}>
          <dt>Members per submission</dt>
          <dd>{task.maxMembersPerSubmission ?? 1}</dd>
        </div>

        <div className={styles.tile}>
          <dt>Participants</dt>
          <dd>
            {task.participants.length} / {task.maxParticipants}
          </dd>
          <span>
            {hasParticipants
              ? task.participants
                  .map((participant) => `${participant.username} (${participant.pointsAwarded} points)`)
                  .join(", ")
              : "No participants yet. Group members can join."}
          </span>
        </div>

        {appliedRuleNames.length > 0 && (
          <div className={`${styles.tile} ${styles.rulesTile}`}>
            <dt>Applied bonus rules</dt>
            <dd>
              <ul className={styles.ruleList}>
                {appliedRuleNames.map((name) => (
                  <li key={name}>{name}</li>
                ))}
              </ul>
            </dd>
          </div>
        )}
      </dl>

      <div className={styles.actions}>
        {!isParticipant && isActive && !isFull && (
          <button className={styles.primaryButton} type="button" onClick={onJoin} disabled={assignmentPending}>
            Join activity
          </button>
        )}
        {!isParticipant && isActive && isFull && <p>This activity is full.</p>}
        {isParticipant && <p>You are assigned to this activity.</p>}
        {!hasParticipants && isActive && (
          <p>
            {canAssignOthers
              ? "No one has joined yet. Join or assign a participant to enable submissions."
              : "No one has joined yet. Join this activity to enable submissions."}
          </p>
        )}
        {canAssignOthers && isActive && !isFull && assignableMembers.length > 0 && (
          <>
            <label>
              Assign a group member
              <select value={selectedAssignee} onChange={(event) => onSelectAssignee(event.target.value)}>
                <option value="">Select a member</option>
                {assignableMembers.map((member) => (
                  <option key={member.username} value={member.username}>
                    {member.username}
                  </option>
                ))}
              </select>
            </label>
            <button
              className={styles.secondaryButton}
              type="button"
              onClick={onAssignSelected}
              disabled={!selectedAssignee || assignmentPending}
            >
              Assign member
            </button>
          </>
        )}
        <button
          className={styles.primaryButton}
          type="button"
          onClick={onSubmit}
          disabled={!isParticipant || !hasParticipants || !isActive}
        >
          Submit task
        </button>
        <button className={styles.secondaryButton} type="button" onClick={onViewSubmissions}>
          View submissions
        </button>
      </div>
    </section>
  );
};
