import { useQueryClient } from "@tanstack/react-query";
import { useRef } from "react";
import { useLocation } from "wouter";

import { getGetTasksForGroupQueryKey, useDeleteTask } from "@/api/model";
import { TaskDTO } from "@/api/schemas";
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

export const TaskItem = ({
                             groupId,
                             task,
                             canDelete,
                         }: {
    groupId: number;
    task: TaskDTO;
    canDelete: boolean;
}) => {
    const dialogRef = useRef<HTMLDialogElement | null>(null);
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

    const handleDelete = () => {
        mutate({
            taskId: task.taskId,
        });
    };

    const due = getDueInfo(task.dueDate);

    return (
        <li className={styles.item} data-priority={task.priority}>
            <div className={styles.main}>
                <h3 className={styles.title}>
                    <button
                        className={styles.titleButton}
                        type="button"
                        onClick={() => navigate(`/groups/${groupId}/tasks/${task.taskId}`)}
                    >
                        {task.title}
                    </button>
                </h3>
                <p className={styles.category}>{task.categoryName}</p>
                <ul className={styles.tags}>
                    <li className={styles.priorityTag}>{PRIORITY_LABEL[task.priority] ?? task.priority}</li>
                    <li>{APPROVAL_LABEL[task.approvalMethod] ?? task.approvalMethod}</li>
                    <li>{EVIDENCE_LABEL[task.evidenceType] ?? task.evidenceType}</li>
                </ul>
            </div>

            <div className={styles.side}>
                <p className={styles.due} data-state={due.state}>
                    {due.label}
                </p>
                <p className={styles.dueDate}>{due.date}</p>
                {canDelete && (
                    <button
                        className={styles.deleteButton}
                        type="button"
                        onClick={() => dialogRef.current?.showModal()}
                    >
                        Delete task
                    </button>
                )}
            </div>

            <dialog
                ref={dialogRef}
                className={styles.confirmDialog}
                onClick={(e) => {
                    if (e.target === e.currentTarget) e.currentTarget.close();
                }}
            >
                <p className={styles.confirmText}>Are you sure you want to delete "{task.title}"?</p>
                <div className={styles.confirmActions}>
                    <button
                        className={styles.confirmCancel}
                        type="button"
                        onClick={() => dialogRef.current?.close()}
                    >
                        Cancel
                    </button>
                    <button
                        className={styles.confirmDelete}
                        type="button"
                        onClick={handleDelete}
                        disabled={isPending}
                    >
                        Delete
                    </button>
                </div>
            </dialog>
        </li>
    );
};