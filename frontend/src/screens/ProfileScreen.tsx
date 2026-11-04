import { useState } from "react";
import { useLocation } from "wouter";

import { useToken } from "@/TokenContext";
import { useGetUser } from "@/api/model";
import { useDeleteUser } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./ProfileScreen.module.css";

const formatBirthDate = (isoDate: string) => {
  const [year, month, day] = isoDate.split("-").map(Number);
  return new Date(year, month - 1, day).toLocaleDateString("en-US", {
    day: "numeric",
    month: "long",
    year: "numeric",
  });
};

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
      <main className={styles.container}>
        <p className={styles.eyebrow}>Account</p>
        <h1 className={styles.title}>Profile settings</h1>
        <section className={styles.profileCard}>
          <div className={styles.identity}>
            <div className={styles.avatar} aria-label="Profile picture placeholder">
              {user?.displayName?.charAt(0).toUpperCase() || user?.username?.charAt(0).toUpperCase()}
            </div>
            <div>
              <h2 className={styles.displayName}>{user?.displayName}</h2>
              <p className={styles.username}>@{user?.username}</p>
            </div>
          </div>
          <dl className={styles.details}>
            <div>
              <dt>Email</dt>
              <dd>{user?.email}</dd>
            </div>
            {user?.birthDate && (
              <div>
                <dt>Birthday</dt>
                <dd>{formatBirthDate(user.birthDate)}</dd>
              </div>
            )}
          </dl>
          <div className={styles.actions}>
            <button className={styles.primaryButton} onClick={() => navigate("/profile/update")}>
              Edit profile
            </button>
            <button className={styles.dangerButton} onClick={openPopUp}>
              Delete account
            </button>
          </div>
        </section>
        {isPopUpOpen && (
          <div className={styles.dialog} role="dialog" aria-modal="true" aria-labelledby="delete-account-title">
            <h2 id="delete-account-title">Delete account</h2>
            <p>To confirm, type your username:</p>
            <input value={typedUsername} onChange={(e) => setTypedUsername(e.target.value)} />
            {typedUsername !== user?.username && typedUsername !== "" && (
              <p className={styles.errorMessage}>Username doesn't match</p>
            )}
            <div className={styles.dialogActions}>
              <button
                className={styles.dangerButton}
                onClick={handleDelete}
                disabled={typedUsername !== user?.username || isPending}
              >
                Confirm
              </button>
              <button className={styles.cancelButton} onClick={closePopUp}>
                Cancel
              </button>
            </div>
          </div>
        )}
      </main>
    </CommonLayout>
  );
};
