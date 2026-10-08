import { useListByGroup } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

export const ActivityList = ({ groupId }: { groupId: number }) => {
  const { data } = useListByGroup(groupId, { fetcher: orvalFetcher });
  const activities = data?.data ?? [];

  const activity = activities.map((activity) => (
    <li key={activity.id}>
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
    </li>
  ));

  return <ul>{activity}</ul>;
};
