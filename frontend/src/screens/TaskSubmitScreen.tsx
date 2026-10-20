import { useLocation, useParams } from "wouter";

import { useGetTasksForGroup, useSubmitTask } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { TaskSubmissionForm } from "@/components/TaskSubmissionForm/TaskSubmissionForm";
import { getApiError } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskSubmitScreen.module.css";

export const TaskSubmitScreen = () => {
  const [, navigate] = useLocation();
  const { id, taskId } = useParams();
  const groupId = Number(id);
  const selectedTaskId = Number(taskId);
  const taskQuery = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });

  const submissionMutation = useSubmitTask({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submissions`),
    },
  });

  const handleSubmit = (values: {
    evidenceType: "IMAGE" | "VIDEO" | "DOCUMENT" | "NONE";
    evidenceUrl: string;
    comment: string;
  }) => {
    submissionMutation.mutate({
      taskId: selectedTaskId,
      data: {
        comment: values.comment || undefined,
        evidence: {
          type: values.evidenceType,
          url: values.evidenceUrl,
        },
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

  const task = taskQuery.data?.data.find((item) => item.taskId === selectedTaskId);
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
          onClick={() => navigate(`/groups/${groupId}/tasks/${selectedTaskId}`)}
        >
          Back to task
        </button>
        <TaskSubmissionForm
          evidenceType={task.evidenceType}
          onSubmit={handleSubmit}
          isSubmitting={submissionMutation.isPending}
        />
        {submissionMutation.isError && (
          <p className={styles.error}>
            {getApiError(submissionMutation.error)?.message ?? "Could not submit the task. Please try again."}
          </p>
        )}
      </main>
    </CommonLayout>
  );
};
