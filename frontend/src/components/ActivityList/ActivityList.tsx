import { useGetMembers, useGetTasksForGroup } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import { ActivityItem } from "./ActivityItem";

export const ActivityList = ({ groupId }: { groupId: number }) => {
  const { data: groupTasks } = useGetTasksForGroup(groupId, {}, { fetcher: orvalFetcher });
  const tasks = groupTasks?.data ?? [];

  const { data: groupMembers } = useGetMembers(groupId, { fetcher: orvalFetcher });
  const members = groupMembers?.data ?? [];

  const canDelete = members.some((member) => member.role === "ADMIN");

  const task = tasks.map((task) => (
    <ActivityItem
      key={task.taskId}
      groupId={groupId}
      task={task}
      canDelete={canDelete}
    ></ActivityItem>
  ));

  return <ul>{task}</ul>;
};
