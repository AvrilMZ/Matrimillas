import { useGetMembers, useGetTasksForGroup } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import { TaskItem } from "./TaskItem";
import styles from "./TaskList.module.css";

export const TaskList = ({ groupId }: { groupId: number }) => {
  const { data: groupTasks, isPending, isError } = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });
  const tasks = groupTasks?.data ?? [];

  const { data: groupMembers } = useGetMembers(groupId, { fetcher: orvalFetcher });
  const members = groupMembers?.data ?? [];

  const canDelete = members.some((member) => member.role === "ADMIN");

  const task = tasks.map((task) => (
    <TaskItem
      key={task.taskId}
      groupId={groupId}
      task={task}
      canDelete={canDelete}
    ></TaskItem>
  ));

  if (isPending) return <p className={styles.status}>Loading tasks...</p>;
  if (isError) return <p className={styles.error}>Could not load tasks.</p>;
  if (tasks.length === 0) return <p className={styles.empty}>No tasks created yet.</p>;

  return <ul className={styles.list}>{task}</ul>;
};
