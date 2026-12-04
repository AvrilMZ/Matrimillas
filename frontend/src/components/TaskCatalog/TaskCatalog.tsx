import { TaskDTO } from "@/api/schemas";
import { addDaysToToday } from "@/config/date";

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
              <span>Tareas del hogar</span>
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
  createTemplate(1, "Cocinar"),
  createTemplate(2, "Lavar la ropa"),
  createTemplate(3, "Lavar los platos"),
  createTemplate(4, "Ordenar"),
  createTemplate(5, "Hacer las compras"),
  createTemplate(6, "Limpiar el baño"),
  createTemplate(7, "Pasar la aspiradora"),
  createTemplate(8, "Sacar la basura"),
];

function createTemplate(taskId: number, title: string): TaskDTO {
  return {
    taskId,
    creator: "template",
    creatorUsername: "template",
    status: "ACTIVE",
    title,
    maxMembersPerSubmission: 1,
    maxParticipants: 1,
    participants: [],
    dueDate: addDaysToToday(1),
    approvalMethod: "NO_APPROVAL_NEEDED",
    priority: "MEDIUM",
    evidenceTypes: [],
    evidenceRequired: false,
    averageValuation: 1,
    categoryName: "Tareas del hogar",
    bonusPreview: {
      baseValue: 1,
      finalValue: 1,
      hasActiveBonusRules: false,
      appliedRuleNames: [],
    },
  };
}
