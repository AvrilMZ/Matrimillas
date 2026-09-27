import { useLocation } from "wouter";
import { useDelete } from "@/services/UserServices";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";

export const ProfileScreen = () => {
  const { mutate } = useDelete();
  const [, navigate] = useLocation();

  const handleDelete = () => {
    mutate(undefined, {
      onSuccess: () => navigate("/login"),
    });
  };

  return (
    <CommonLayout>
      <h1>Profile Settings</h1>
      <button onClick={handleDelete}>Delete account</button>
    </CommonLayout>
  );
};
