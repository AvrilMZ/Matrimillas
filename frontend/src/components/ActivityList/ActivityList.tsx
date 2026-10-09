import { useGetMembers, useGetUser, useListByGroup } from "@/api/model";
import { ActivityDTO } from "@/api/schemas";
import { orvalFetcher } from "@/orval-fetcher";

import { ActivityItem } from "./ActivityItem";

export const ActivityList = ({ groupId }: { groupId: number }) => {
  const { data: groupActivities } = useListByGroup(groupId, { fetcher: orvalFetcher });
  const activities = groupActivities?.data ?? [];

  const { data: userData } = useGetUser({ fetcher: orvalFetcher });
  const username = userData?.data.username ?? "";

  const { data: groupMembers } = useGetMembers(groupId, { fetcher: orvalFetcher });
  const members = groupMembers?.data ?? [];

  const userIsAdmin = () => {
    return members?.some((member) => member.username === username && member.role === "ADMIN");
  };

  const userCreatedActivity = (activity: ActivityDTO) => {
    return activity.createdByUsername === username;
  };

  const canDelete = (activity: ActivityDTO) => {
    return activity.status === "ACTIVE" && (userIsAdmin() || userCreatedActivity(activity));
  };

  const activity = activities.map((activity) => (
    <ActivityItem
      key={activity.id}
      groupId={groupId}
      activity={activity}
      canDelete={canDelete(activity)}
    ></ActivityItem>
  ));

  return <ul>{activity}</ul>;
};
