import { useState } from "react";
import { useLocation } from "wouter";

import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useToken } from "@/services/TokenContext";
import { useDelete } from "@/services/UserServices";

// TODO: sacar esto después de tener el endpoint para tener data de perfil (*)
const getUsernameFromToken = (accessToken: string): string => {
  const payload = accessToken.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
  return JSON.parse(atob(payload)).sub;
};

export const ProfileScreen = () => {
  const { mutate, isPending } = useDelete();
  const [, navigate] = useLocation();
  const [isPopUpOpen, setPopUpOpen] = useState(false);
  const [typedUsername, setTypedUsername] = useState("");
  const [tokenState] = useToken();

  // TODO: cambiar esta línea después (*)
  const username = tokenState.state === "LOGGED_IN" ? getUsernameFromToken(tokenState.tokens.accessToken) : "";

  const handleDelete = () => {
    mutate(undefined, {
      onSuccess: () => navigate("/login"),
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
      <button onClick={openPopUp}>Delete account</button>
      {isPopUpOpen && (
        <div>
          <p>To confirm, type your username:</p>
          <input value={typedUsername} onChange={(e) => setTypedUsername(e.target.value)} />
          <button onClick={handleDelete} disabled={typedUsername !== username || isPending}>
            Confirm
          </button>
          <button onClick={closePopUp}>Cancel</button>
        </div>
      )}
    </CommonLayout>
  );
};
