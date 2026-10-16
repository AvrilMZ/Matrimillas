import { useQueryClient } from "@tanstack/react-query";
import { useRef } from "react";

import { getGetTasksForGroupQueryKey, useDeleteTask } from "@/api/model";
import { TaskDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

export const ActivityItem = ({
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

  const { mutate } = useDeleteTask({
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

  return (
    <li>
      <strong>
        <u>{task.title}</u>
      </strong>
      <p>
        <strong>Due date:</strong> {new Date(task.dueDate).toLocaleDateString()}
      </p>
      <p>
        <strong>Category:</strong> {task.categoryName}
      </p>
      <p>
        <strong>Priority:</strong> {task.priority}
      </p>
      <p>
        <strong>Approval:</strong> {task.approvalMethod}
      </p>
      <p>
        <strong>Evidence:</strong> {task.evidenceType}
      </p>
      {canDelete && <button onClick={() => dialogRef.current?.showModal()}>Delete task</button>}
      <dialog ref={dialogRef}>
        <p>Are you sure you want to delete "{task.title}"?</p>
        <button onClick={handleDelete}>Delete</button>
        <button onClick={() => dialogRef.current?.close()}>Cancel</button>
      </dialog>
    </li>
  );
};
