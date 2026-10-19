import { TaskDTO } from "@/api/schemas";

import styles from "./TaskCatalog.module.css";

export const Catalog = ({ onSelect }: { onSelect: (task: TaskDTO) => void }) => {
  const tasks = PREDEFINED_TASKS;

  return (
    <ul className={styles.list}>
      {tasks.map((task) => (
        <li key={task.taskId}>
          <button type="button" onClick={() => onSelect(task)}>
            <span className={styles.templateIcon}>✓</span>
            <span className={styles.templateContent}>
              <strong>{task.title}</strong>
              <span>Household chores</span>
            </span>
            <span className={styles.templateArrow} aria-hidden="true">
              ›
            </span>
          </button>
        </li>
      ))}
    </ul>
  );
};

const PREDEFINED_TASKS: TaskDTO[] = [
  createTemplate(1, "Cook"),
  createTemplate(2, "Do the laundry"),
  createTemplate(3, "Wash the dishes"),
  createTemplate(4, "Tidy up"),
  createTemplate(5, "Grocery shopping"),
  createTemplate(6, "Clean the bathroom"),
  createTemplate(7, "Vacuum"),
  createTemplate(8, "Take out the trash"),
];

function createTemplate(taskId: number, title: string): TaskDTO {
  return {
    taskId,
    creator: "template",
    status: "ACTIVE",
    title,
    maxMembersPerSubmission: 1,
    dueDate: new Date(Date.now() + 24 * 60 * 60 * 1000).toISOString(),
    approvalMethod: "NO_APPROVAL_NEEDED",
    priority: "MEDIUM",
    evidenceType: "NONE",
    categoryName: "Tareas del hogar",
  };
}
