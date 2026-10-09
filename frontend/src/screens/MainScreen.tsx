import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { GroupList } from "@/components/GroupList/GroupList";

export const MainScreen = () => {
  return (
    <CommonLayout>
      <h1>Dashboard</h1>
      <h2>My groups</h2>
      <GroupList />
    </CommonLayout>
  );
};
