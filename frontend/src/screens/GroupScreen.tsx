import { useLocation, useParams } from "wouter";

import { useGetGroupById } from "@/api/model";
import { ActivityList } from "@/components/ActivityList/ActivityList";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

export const GroupScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();

  const { data: groupData } = useGetGroupById(Number(id), { fetcher: orvalFetcher });
  const group = groupData?.data;

  return (
    <CommonLayout>
      <h1>{group?.name}</h1>
      <button onClick={() => navigate(`/groups/${id}/activities/new`)}>New activity</button>
      <h2>Activities</h2>
      <ActivityList groupId={Number(id)} />
    </CommonLayout>
  );
};
