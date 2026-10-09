import { useQueryClient } from "@tanstack/react-query";
import { useRef } from "react";

import { getListByGroupQueryKey, useDelete, useGetUser } from "@/api/model";
import { ActivityDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

export const ActivityItem = ({
  groupId,
  activity,
  canDelete,
}: {
  groupId: number;
  activity: ActivityDTO;
  canDelete: boolean;
}) => {
  const dialogRef = useRef<HTMLDialogElement | null>(null);
  const queryClient = useQueryClient();

  const { data: userData } = useGetUser({ fetcher: orvalFetcher });
  const username = userData?.data.username ?? "";

  const { mutate } = useDelete({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        (dialogRef.current?.close(), queryClient.invalidateQueries({ queryKey: getListByGroupQueryKey(groupId) }));
      },
    },
  });

  const handleDelete = () => {
    if (activity.id === undefined) return;
    mutate({
      groupId: groupId,
      activityId: activity.id,
      params: { username: username },
    });
  };

  return (
    <li>
      <strong>
        <u>{activity.name}</u>
      </strong>
      <p>
        <strong>Description:</strong> {activity.description}
      </p>
      <p>
        <strong>Deadline:</strong> {activity.deadline}
      </p>
      <p>
        <strong>Status:</strong> {activity.status}
      </p>
      {canDelete && <button onClick={() => dialogRef.current?.showModal()}>Delete activity</button>}
      <dialog ref={dialogRef}>
        <p>Are you sure you want to delete "{activity.name}"?</p>
        <button onClick={handleDelete}>Delete</button>
        <button onClick={() => dialogRef.current?.close()}>Cancel</button>
      </dialog>
    </li>
  );
};
