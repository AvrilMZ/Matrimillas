import type { TaskDTO } from "@/api/schemas";
import styles from "./TaskDetails.module.css";

type TaskDetailsProps = {
    task: TaskDTO,
    onSubmit: () => void;
    onViewSubmissions: () => void;
}

export const TaskDetails = ({
                                task,
                                onSubmit,
                                onViewSubmissions,
                            }: TaskDetailsProps) => {
    return (
        <section className={styles.card}>
            <p className={styles.eyebrow}>Task details</p>
            <h1 className={styles.title}>{task.title}</h1>

            <div className={styles.details}>
                <p><strong>Status:</strong> <span className={styles.badge}>{task.status}</span></p>
                <p><strong>Category:</strong> {task.categoryName}</p>
                <p><strong>Priority:</strong> {task.priority}</p>
                <p><strong>Due date:</strong> {new Date(task.dueDate).toLocaleDateString()}</p>
                <p><strong>Approval method:</strong> {task.approvalMethod}</p>
                <p><strong>Evidence:</strong> {task.evidenceType}</p>
                <p><strong>Members per submission:</strong> {task.maxMembersPerSubmission}</p>
            </div>

            <div className={styles.actions}>
                <button className={styles.primaryButton} onClick={onSubmit}>Submit task</button>
                <button className={styles.secondaryButton} onClick={onViewSubmissions}>View submissions</button>
            </div>
        </section>
    );
};