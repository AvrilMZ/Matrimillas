import { useGetTasksForGroup } from "@/api/model";
import { TaskDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./ActivityCatalog.module.css";

export const Catalog = ({ groupId, onSelect }: { groupId: number; onSelect: (task: TaskDTO) => void }) => {
  const { data } = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });
  const tasks = [...(data?.data ?? [])].sort((a, b) => b.taskId - a.taskId).slice(0, 7);

  return (
    <ul className={styles.list}>
      {tasks.map((task) => (
        <li key={task.taskId}>
          <button type="button" onClick={() => onSelect(task)}>
            <strong>{task.title}</strong>
            <p>
              {task.categoryName} · {task.priority} · due {new Date(task.dueDate).toLocaleDateString()}
            </p>
          </button>
        </li>
      ))}
    </ul>
  );
};
