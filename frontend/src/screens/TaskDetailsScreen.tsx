import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useLocation, useParams } from "wouter";

import {
  assignParticipant,
  getGetTasksForGroupQueryKey,
  useGetLeaderboard,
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

  const tasksQuery = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  // Solo para mostrar display names en el selector; si falla, se usan los usernames.
  const leaderboardQuery = useGetLeaderboard(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const assignmentMutation = useMutation({
    mutationFn: (username?: string) =>
      assignParticipant(selectedTaskId, username ? { username } : {}, undefined, orvalFetcher),
    onSuccess: () => {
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

  const task = tasksQuery.data.data.find((currentTask) => currentTask.taskId === selectedTaskId);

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
  const displayNames = new Map(
    (leaderboardQuery.data?.data ?? []).map((entry) => [entry.username, entry.displayName]),
  );
  const members = membersQuery.data.data.map((member) => ({
    ...member,
    displayName: member.username ? displayNames.get(member.username) : undefined,
  }));

  return (
    <CommonLayout>
      <main className={styles.container}>
        <TaskDetails
          task={task}
          titleAction={task.status !== "DELETED" && <FavoriteButton groupId={groupId} taskId={task.taskId} />}
          currentUsername={currentUsername}
          members={members}
          canAssignOthers={task.creatorUsername === currentUsername}
          assignmentPending={assignmentMutation.isPending}
          onJoin={() => assignmentMutation.mutate()}
          onAssign={(username) => assignmentMutation.mutate(username)}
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
