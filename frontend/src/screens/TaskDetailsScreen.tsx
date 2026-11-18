import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useLocation, useParams } from "wouter";

import {
  assignParticipant,
  getGetTasksForGroupQueryKey,
  useGetMembers,
  useGetTasksForGroup,
  useGetUser,
} from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { FavoriteButton } from "@/components/FavoriteButton/FavoriteButton";
import { TaskDetails } from "@/components/TaskDetails/TaskDetails";
import { TaskValuationGraph } from "@/components/TaskValuationGraph/TaskValuationGraph";
import { getApiError } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskDetailsScreen.module.css";

export const TaskDetailsScreen = () => {
  const [, navigate] = useLocation();
  const { id, taskId } = useParams();

  const groupId = Number(id);
  const selectedTaskId = Number(taskId);
  const queryClient = useQueryClient();
  const [selectedAssignee, setSelectedAssignee] = useState("");

  const tasksQuery = useGetTasksForGroup(groupId, { size: 100 }, { fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const assignmentMutation = useMutation({
    mutationFn: (username?: string) =>
      assignParticipant(selectedTaskId, username ? { username } : {}, undefined, orvalFetcher),
    onSuccess: () => {
      setSelectedAssignee("");
      return queryClient.invalidateQueries({ queryKey: getGetTasksForGroupQueryKey(groupId, {}) });
    },
  });

  if (tasksQuery.isPending) {
    return (
      <CommonLayout>
        <p className={styles.status}>Loading task...</p>
      </CommonLayout>
    );
  }

  if (tasksQuery.isError) {
    return (
      <CommonLayout>
        <p className={styles.error}>Could not load the task.</p>
      </CommonLayout>
    );
  }

  const task = tasksQuery.data.data.content?.find((currentTask) => currentTask.taskId === selectedTaskId);

  if (!task) {
    return (
      <CommonLayout>
        <p className={styles.error}>Task not found.</p>
      </CommonLayout>
    );
  }

  if (membersQuery.isPending || userQuery.isPending) {
    return (
      <CommonLayout>
        <p className={styles.status}>Loading participants...</p>
      </CommonLayout>
    );
  }

  if (membersQuery.isError || userQuery.isError) {
    return (
      <CommonLayout>
        <p className={styles.error}>Could not load participants.</p>
      </CommonLayout>
    );
  }

  const currentUsername = userQuery.data.data.username ?? "";

  return (
    <CommonLayout>
      <main className={styles.container}>
        <TaskDetails
          task={task}
          titleAction={task.status !== "DELETED" && <FavoriteButton groupId={groupId} taskId={task.taskId} />}
          currentUsername={currentUsername}
          members={membersQuery.data.data}
          canAssignOthers={task.creatorUsername === currentUsername}
          selectedAssignee={selectedAssignee}
          assignmentPending={assignmentMutation.isPending}
          onJoin={() => assignmentMutation.mutate()}
          onSelectAssignee={setSelectedAssignee}
          onAssignSelected={() => assignmentMutation.mutate(selectedAssignee)}
          onBack={() => navigate(`/groups/${groupId}`)}
          onSubmit={() => navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submit`)}
          onViewSubmissions={() => navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submissions`)}
        />
        <TaskValuationGraph taskId={selectedTaskId} />
        {assignmentMutation.isError && <p className={styles.error}>{getApiError(assignmentMutation.error)?.message}</p>}
      </main>
    </CommonLayout>
  );
};
