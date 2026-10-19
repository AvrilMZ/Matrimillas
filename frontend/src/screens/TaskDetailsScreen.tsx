import { useLocation, useParams } from "wouter";

import { useGetTasksForGroup } from "@/api/model";
import { TaskDetails } from "@/components/TaskDetails/TaskDetails";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";
import styles from "./TaskDetailsScreen.module.css";

export const TaskDetailsScreen = () => {
    const [, navigate] = useLocation();
    const { id, taskId } = useParams();

    const groupId = Number(id);
    const selectedTaskId = Number(taskId);

    const tasksQuery = useGetTasksForGroup(
        groupId,
        {},
        { fetcher: orvalFetcher }
    );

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

    const task = tasksQuery.data.data.find(
        (currentTask) => currentTask.taskId === selectedTaskId
    );

    if (!task) {
        return (
            <CommonLayout>
                <p className={styles.error}>Task not found.</p>
            </CommonLayout>
        );
    }

    return (
        <CommonLayout>
            <main className={styles.container}>
                <button className={styles.backButton} type="button" onClick={() => navigate(`/groups/${groupId}`)}>
                    Back to group
                </button>
                <TaskDetails
                    task={task}
                    onSubmit={() =>
                        navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submit`)
                    }
                    onViewSubmissions={() =>
                        navigate(`/groups/${groupId}/tasks/${selectedTaskId}/submissions`)
                    }
                />
            </main>
        </CommonLayout>
    );
};