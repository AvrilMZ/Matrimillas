import { useGetMembers, useGetTasksForGroup, useGetUser } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import { ActivityItem } from "./ActivityItem";
import { TaskDTO } from "@/api/schemas";

export const ActivityList = ({ groupId }: { groupId: number }) => {
  const { data: groupTasks } = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });
  const tasks = groupTasks?.data ?? [];

  const { data: groupMembers } = useGetMembers(groupId, { fetcher: orvalFetcher });
  const members = groupMembers?.data ?? [];

  const { data: userData } = useGetUser({ fetcher: orvalFetcher });

  const userIsAdmin = () => {
    return members?.some((member) => member.username === userData?.data.username 
    && member.role === "ADMIN");
  };

  const userCreatedTask = (task: TaskDTO) => {
    return task.creator === userData?.data.username;
  };

  const canDelete = (task: TaskDTO) => {
    return task.status === "ACTIVE" && (userIsAdmin() || userCreatedTask(task));
  };


  const task = tasks.map((task) => (
    <ActivityItem
      key={task.taskId}
      groupId={groupId}
      task={task}
      canDelete={canDelete(task)}
    ></ActivityItem>
  ));

  return <ul>{task}</ul>;
};
