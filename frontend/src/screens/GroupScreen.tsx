import { useRef } from "react";
import { useParams } from "wouter";

import { useGetGroupById } from "@/api/model";
import { ActivityList } from "@/components/ActivityList/ActivityList";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

export const GroupScreen = () => {
  const { id } = useParams();
  const dialogRef = useRef<HTMLDialogElement | null>(null);

  const { data: groupData } = useGetGroupById(Number(id), { fetcher: orvalFetcher });
  const group = groupData?.data;

  return (
    <CommonLayout>
      <h1>{group?.name}</h1>
      <button onClick={() => dialogRef.current?.showModal()}>New activity</button>
      <ActivityList groupId={Number(id)} />
      <dialog ref={dialogRef}></dialog>
    </CommonLayout>
  );
};
