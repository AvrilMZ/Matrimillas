import { useEffect, useState } from "react";

import { useGetMembers, useGetTasksForGroup, useGetUser } from "@/api/model";
import { TaskDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

import { TaskItem } from "./TaskItem";
import styles from "./TaskList.module.css";

const PAGE_SIZE = 20;

export const TaskList = ({ groupId }: { groupId: number }) => {
  const [page, setPage] = useState(0);

  const {
    data: groupTasks,
    isPending,
    isError,
    isFetching,
  } = useGetTasksForGroup(groupId, { page, size: PAGE_SIZE }, { fetcher: orvalFetcher });
  const pagedTasks = groupTasks?.data;
  const tasks = pagedTasks?.content ?? [];
  const totalPages = pagedTasks?.totalPages ?? 1;
  const currentPage = pagedTasks?.page ?? page;

  const { data: groupMembers } = useGetMembers(groupId, { fetcher: orvalFetcher });
  const members = groupMembers?.data ?? [];

  const { data: userData } = useGetUser({ fetcher: orvalFetcher });

  useEffect(() => setPage(0), [groupId]);

  useEffect(() => {
    if (pagedTasks && currentPage >= totalPages) {
      setPage(Math.max(0, totalPages - 1));
    }
  }, [pagedTasks, currentPage, totalPages]);

  const userIsAdmin = () =>
    members.some((member) => member.username === userData?.data.username && member.role === "ADMIN");

  const userCreatedTask = (task: TaskDTO) => task.creator === userData?.data.username;

  const canDelete = (task: TaskDTO) => task.status === "ACTIVE" && (userIsAdmin() || userCreatedTask(task));

  const task = tasks.map((task) => (
    <TaskItem
      key={task.taskId}
      groupId={groupId}
      task={task}
      canDelete={canDelete(task)}
      currentUsername={userData?.data.username}
    ></TaskItem>
  ));

  if (isPending) return <p className={styles.status}>Loading tasks...</p>;
  if (isError) return <p className={styles.error}>Could not load tasks.</p>;
  if (tasks.length === 0) return <p className={styles.empty}>No tasks created yet.</p>;

  return (
    <>
      <ul className={styles.list}>{task}</ul>
      <nav className={styles.pagination} aria-label="Task pages">
        <button
          type="button"
          className={styles.pageButton}
          onClick={() => setPage((current) => current - 1)}
          disabled={currentPage <= 0 || isFetching}
        >
          Previous
        </button>
        <span className={styles.pageStatus}>
          Page {currentPage + 1} of {Math.max(totalPages, 1)} · {pagedTasks?.totalElements ?? tasks.length} tasks
        </span>
        <button
          type="button"
          className={styles.pageButton}
          onClick={() => setPage((current) => current + 1)}
          disabled={(pagedTasks?.last ?? true) || isFetching}
        >
          Next
        </button>
      </nav>
    </>
  );
};
