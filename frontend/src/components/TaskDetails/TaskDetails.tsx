import type { TaskDTO } from "@/api/schemas";

import styles from "./TaskDetails.module.css";

type TaskDetailsProps = {
    task: TaskDTO;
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

export const TaskDetails = ({ task, onBack, onSubmit, onViewSubmissions }: TaskDetailsProps) => {
    const due = getDueInfo(task.dueDate);

    return (
        <section className={styles.card}>
            <header className={styles.header}>
                <div className={styles.heading}>
                    <p className={styles.eyebrow}>Task details</p>
                    <h1 className={styles.title}>{task.title}</h1>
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
                    <dt>Category</dt>
                    <dd>{task.categoryName}</dd>
                </div>

                <div className={styles.tile}>
                    <dt>Approval method</dt>
                    <dd>{APPROVAL_LABEL[task.approvalMethod] ?? task.approvalMethod}</dd>
                </div>

                <div className={styles.tile}>
                    <dt>Evidence required</dt>
                    <dd>{EVIDENCE_LABEL[task.evidenceType] ?? task.evidenceType}</dd>
                </div>

                <div className={styles.tile}>
                    <dt>Members per submission</dt>
                    <dd>{task.maxMembersPerSubmission ?? 1}</dd>
                </div>
            </dl>

            <div className={styles.actions}>
                <button className={styles.primaryButton} type="button" onClick={onSubmit}>
                    Submit task
                </button>
                <button className={styles.secondaryButton} type="button" onClick={onViewSubmissions}>
                    View submissions
                </button>
            </div>
        </section>
    );
};