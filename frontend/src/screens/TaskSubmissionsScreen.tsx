import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useLocation, useParams } from "wouter";

import {
  getGetBalanceQueryKey,
  getGetSubmissionsQueryKey,
  useGetMembers,
  useGetSubmissions,
  useGetUser,
  useReviewSubmission,
} from "@/api/model";
import type { TaskSubmissionDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { TaskSubmissions } from "@/components/TaskSubmissions/TaskSubmissions";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./TaskSubmissionsScreen.module.css";

export const TaskSubmissionsScreen = () => {
  const [, navigate] = useLocation();
  const { id, taskId } = useParams();
  const groupId = Number(id);
  const selectedTaskId = Number(taskId);
  const queryClient = useQueryClient();
  const [reviewingSubmissionId, setReviewingSubmissionId] = useState<number>();

  const submissionsQuery = useGetSubmissions(selectedTaskId, { fetcher: orvalFetcher });
  const membersQuery = useGetMembers(groupId, { fetcher: orvalFetcher });
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const reviewMutation = useReviewSubmission({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => {
        setReviewingSubmissionId(undefined);
        void queryClient.invalidateQueries({ queryKey: getGetBalanceQueryKey(groupId) });
        return queryClient.invalidateQueries({ queryKey: getGetSubmissionsQueryKey(selectedTaskId) });
      },
      onError: () => setReviewingSubmissionId(undefined),
    },
  });

  const submissions = submissionsQuery.data?.data ?? [];
  const currentUsername = userQuery.data?.data.username;
  const canReviewGroup = membersQuery.data?.data.some(
    (member) => member.username === currentUsername && (member.role === "ADMIN" || member.role === "REVIEWER"),
  );

  const canReview = (submission: TaskSubmissionDTO) =>
    Boolean(canReviewGroup && submission.submittedByUsername !== currentUsername && submission.status === "PENDING");

  const handleReview = (submissionId: number, values: { result: "APPROVED" | "REJECTED"; comment: string }) => {
    setReviewingSubmissionId(submissionId);
    reviewMutation.mutate({
      submissionId,
      data: { result: values.result, comment: values.comment || undefined },
    });
  };

  return (
    <CommonLayout>
      <main className={styles.container}>
        {(submissionsQuery.isPending || membersQuery.isPending || userQuery.isPending) && (
          <p className={styles.status}>Loading submissions...</p>
        )}
        {(submissionsQuery.isError || membersQuery.isError || userQuery.isError) && (
          <p className={styles.error}>Could not load submissions.</p>
        )}
        {!submissionsQuery.isPending && !submissionsQuery.isError && (
          <TaskSubmissions
            submissions={submissions}
            onBack={() => navigate(`/groups/${groupId}/tasks/${selectedTaskId}`)}
            canReview={canReview}
            onReview={handleReview}
            reviewingSubmissionId={reviewingSubmissionId}
          />
        )}
        {reviewMutation.isError && <p className={styles.error}>Could not send the review. Please try again.</p>}
      </main>
    </CommonLayout>
  );
};
