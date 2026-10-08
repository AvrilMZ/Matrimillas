import { useState } from "react";
import { useLocation } from "wouter";

import { useToken } from "@/TokenContext";
import { useGetUser } from "@/api/model";
import { useDeleteUser } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

export const ProfileScreen = () => {
  const { data } = useGetUser({ fetcher: orvalFetcher });
  const { mutate, isPending } = useDeleteUser({ fetcher: orvalFetcher });
  const [, navigate] = useLocation();
  const [isPopUpOpen, setPopUpOpen] = useState(false);
  const [typedUsername, setTypedUsername] = useState("");
  const [, setToken] = useToken();

  const user = data?.data;

  const handleDelete = () => {
    mutate(undefined, {
      onSuccess: () => {
        setToken({ state: "LOGGED_OUT" });
        navigate("/login");
      },
    });
  };

  const openPopUp = () => {
    setPopUpOpen(true);
    setTypedUsername("");
  };

  const closePopUp = () => {
    setPopUpOpen(false);
  };

  return (
    <CommonLayout>
      <h1>Profile Settings</h1>
      <h2>{user?.displayName}</h2>
      <p>@{user?.username}</p>
      <p>{user?.email}</p>
      <button onClick={() => navigate("/profile/update")}>Edit profile</button>
      <button onClick={openPopUp}>Delete account</button>
      {isPopUpOpen && (
        <div>
          <p>To confirm, type your username:</p>
          <input value={typedUsername} onChange={(e) => setTypedUsername(e.target.value)} />
          <button onClick={handleDelete} disabled={typedUsername !== user?.username || isPending}>
            Confirm
          </button>
          <button onClick={closePopUp}>Cancel</button>
        </div>
      )}
    </CommonLayout>
  );
};
