import { useQueryClient } from "@tanstack/react-query";
import { type FormEvent, useRef, useState } from "react";
import { useLocation } from "wouter";

import { getGetTasksForGroupQueryKey, useCreateOrUpdateTaskValuation, useDeleteTask } from "@/api/model";
import { TaskDTO } from "@/api/schemas";
import { FavoriteButton } from "@/components/FavoriteButton/FavoriteButton";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskList.module.css";

const PRIORITY_LABEL: Record<string, string> = {
  LOW: "Low priority",
  MEDIUM: "Medium priority",
  HIGH: "High priority",
};

const APPROVAL_LABEL: Record<string, string> = {
  NO_APPROVAL_NEEDED: "No approval",
  ONE_REVIEWER_APPROVED: "One reviewer",
  ALL_REVIEWERS_APPROVED: "All reviewers",
};

const EVIDENCE_LABEL: Record<string, string> = {
  NONE: "No evidence",
  IMAGE: "Image evidence",
  VIDEO: "Video evidence",
  DOCUMENT: "Document evidence",
};

// dueDate llega como "2026-10-19T00:00:00.000Z". Se usa solo la parte de fecha
// para que la zona horaria local no la corra al día anterior.
const getDueInfo = (iso: string) => {
  const [y, m, d] = iso.slice(0, 10).split("-").map(Number);
  const due = new Date(y, m - 1, d);
  const now = new Date();
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
  const days = Math.round((due.getTime() - today.getTime()) / 86_400_000);

  const date = due.toLocaleDateString("en-US", {
    month: "short",
    day: "numeric",
    year: "numeric",
  });

  if (days < 0) return { state: "overdue", label: "Overdue", date };
  if (days === 0) return { state: "today", label: "Due today", date };
  if (days === 1) return { state: "soon", label: "Due tomorrow", date };
  if (days <= 7) return { state: "soon", label: `Due in ${days} days`, date };
  return { state: "later", label: "Due", date };
};

type TaskItemProps = {
  groupId: number;
  task: TaskDTO;
  canDelete: boolean;
  currentUsername?: string;
};

export const TaskItem = ({ groupId, task, canDelete, currentUsername }: TaskItemProps) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const valueDialogRef = useRef<HTMLDialogElement | null>(null);
  const valueInputRef = useRef<HTMLInputElement | null>(null);
  const [value, setValue] = useState("");
  const queryClient = useQueryClient();
  const [, navigate] = useLocation();

  const { mutate, isPending } = useDeleteTask({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => (
        dialogRef.current?.close(),
        queryClient.invalidateQueries({ queryKey: getGetTasksForGroupQueryKey(groupId, {}) })
      ),
    },
  });

  const {
    mutate: valueTask,
    isPending: isValuing,
    error: valueError,
    reset: resetValueError,
  } = useCreateOrUpdateTaskValuation({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => (
        valueDialogRef.current?.close(),
        queryClient.invalidateQueries({ queryKey: getGetTasksForGroupQueryKey(groupId, {}) })
      ),
    },
  });

  const handleDelete = () => {
    mutate({
      taskId: task.taskId,
    });
  };

  const openValueDialog = () => {
    resetValueError();
    setValue("");
    valueDialogRef.current?.showModal();
    valueInputRef.current?.focus();
  };

  const handleValue = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!currentUsername || !value) return;

    valueTask({
      taskId: task.taskId,
      username: currentUsername,
      data: { value: Number(value) },
    });
  };

  const canValue = task.status === "ACTIVE" && Boolean(currentUsername);
  const due = getDueInfo(task.dueDate);
  const bonusPreview = task.bonusPreview;
  const hasActiveBonusRules = bonusPreview?.hasActiveBonusRules ?? false;
  const appliedRuleNames = bonusPreview?.appliedRuleNames ?? [];
  const baseValue = bonusPreview?.baseValue ?? task.averageValuation;
  const finalValue = bonusPreview?.finalValue ?? baseValue;
  const hasAppliedBonus = appliedRuleNames.length > 0 && finalValue !== baseValue;

  return (
    <li className={styles.item} data-priority={task.priority} data-bonus={hasActiveBonusRules ? "true" : undefined}>
      <div className={styles.main}>
        <div className={styles.titleRow}>
          <h3 className={styles.title}>
            <button
              className={styles.titleButton}
              type="button"
              onClick={() => navigate(`/groups/${groupId}/tasks/${task.taskId}`)}
            >
              {task.title}
            </button>
          </h3>
          {task.status !== "DELETED" && <FavoriteButton groupId={groupId} taskId={task.taskId} />}
        </div>
        <p className={styles.category}>
          {task.categoryName}
          {hasActiveBonusRules && (
            <span
              className={styles.bonusBadge}
              title={
                appliedRuleNames.length > 0
                  ? `Applies today: ${appliedRuleNames.join(", ")}`
                  : "Active bonus rules for this task"
              }
            >
              Bonus rules
            </span>
          )}
        </p>
        <ul className={styles.tags}>
          <li className={styles.priorityTag}>{PRIORITY_LABEL[task.priority] ?? task.priority}</li>
          <li>{APPROVAL_LABEL[task.approvalMethod] ?? task.approvalMethod}</li>
          <li>{task.evidenceType ? (EVIDENCE_LABEL[task.evidenceType] ?? task.evidenceType) : EVIDENCE_LABEL.NONE}</li>
          <li>
            {hasAppliedBonus ? (
              <>
                Valuation: <span className={styles.baseValue}>{baseValue}</span>
                <span aria-hidden="true"> → </span>
                <strong className={styles.bonusValue}>{finalValue}</strong>
              </>
            ) : (
              <>Valuation: {baseValue}</>
            )}
          </li>
        </ul>
      </div>

      <div className={styles.side}>
        <p className={styles.due} data-state={due.state}>
          {due.label}
        </p>
        <p className={styles.dueDate}>{due.date}</p>
        {canValue && (
          <button className={styles.valueButton} type="button" onClick={openValueDialog}>
            Value task
          </button>
        )}
        {canDelete && (
          <button className={styles.deleteButton} type="button" onClick={() => dialogRef.current?.showModal()}>
            Delete task
          </button>
        )}
      </div>

      <dialog
        ref={valueDialogRef}
        className={styles.confirmDialog}
        onClick={(e) => {
          if (e.target === e.currentTarget) e.currentTarget.close();
        }}
      >
        <form className={styles.valueForm} onSubmit={handleValue}>
          <p className={styles.confirmText}>How many points do you value "{task.title}"?</p>
          <label className={styles.valueLabel} htmlFor={`task-value-${task.taskId}`}>
            Value
          </label>
          <input
            ref={valueInputRef}
            id={`task-value-${task.taskId}`}
            className={styles.valueInput}
            type="number"
            min={1}
            step={1}
            value={value}
            onChange={(e) => setValue(e.target.value)}
            required
          />
          {valueError && <p className={styles.valueError}>{getApiErrorMessage(valueError)}</p>}
          <div className={styles.confirmActions}>
            <button className={styles.confirmCancel} type="button" onClick={() => valueDialogRef.current?.close()}>
              Cancel
            </button>
            <button className={styles.valueSave} type="submit" disabled={isValuing || !value || Number(value) < 1}>
              Save value
            </button>
          </div>
        </form>
      </dialog>

      <dialog
        ref={dialogRef}
        className={styles.confirmDialog}
        onClick={(e) => {
          if (e.target === e.currentTarget) e.currentTarget.close();
        }}
      >
        <p className={styles.confirmText}>Are you sure you want to delete "{task.title}"?</p>
        <div className={styles.confirmActions}>
          <button className={styles.confirmCancel} type="button" onClick={() => dialogRef.current?.close()}>
            Cancel
          </button>
          <button className={styles.confirmDelete} type="button" onClick={handleDelete} disabled={isPending}>
            Delete
          </button>
        </div>
      </dialog>
    </li>
  );
};
