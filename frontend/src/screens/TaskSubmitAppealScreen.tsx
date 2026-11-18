import { useQueryClient } from "@tanstack/react-query";
import { useLocation, useParams } from "wouter";

import { getGetSubmissionsQueryKey, useGetTasksForGroup, useSubmitAppeal } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { TaskSubmitAppealForm } from "@/components/TaskSubmitAppealForm/TaskSubmitAppealForm";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskSubmitScreen.module.css";

export const TaskSubmitAppealScreen = () => {
  const [, navigate] = useLocation();
  const { id, taskId, submissionId } = useParams();
  const groupId = Number(id);
  const selectedTaskId = Number(taskId);
  const taskQuery = useGetTasksForGroup(groupId, { size: 100 }, { fetcher: orvalFetcher });

  const queryClient = useQueryClient();

  const appealMutation = useSubmitAppeal({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: async () => {
        await queryClient.invalidateQueries({ queryKey: getGetSubmissionsQueryKey(selectedTaskId) });
        navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submissions`);
      },
    },
  });

  const handleSubmit = (values: { comment: string; files: File[] }) => {
    appealMutation.mutate({
      appealedSubmissionId: Number(submissionId),
      data: {
        comment: values.comment.trim() || undefined,
        files: values.files,
      },
    });
  };

  if (taskQuery.isPending) {
    return (
      <CommonLayout>
        <main className={styles.container}>
          <p>Loading task...</p>
        </main>
      </CommonLayout>
    );
  }

  const task = taskQuery.data?.data.content?.find((item) => item.taskId === selectedTaskId);
  if (!task) {
    return (
      <CommonLayout>
        <main className={styles.container}>
          <p>Task not found.</p>
        </main>
      </CommonLayout>
    );
  }

  return (
    <CommonLayout>
      <main className={styles.container}>
        <button
          className={styles.backButton}
          type="button"
          onClick={() => navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submissions`)}
        >
          Back to submissions
        </button>
        <TaskSubmitAppealForm
          evidenceTypes={task.evidenceTypes}
          onSubmit={handleSubmit}
          isSubmitting={appealMutation.isPending}
        />
        {appealMutation.isError && <p className={styles.error}>Could not submit the re-review. Please try again.</p>}
      </main>
    </CommonLayout>
  );
};
