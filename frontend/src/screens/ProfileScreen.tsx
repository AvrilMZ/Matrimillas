import { useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { useLocation } from "wouter";

import { useToken } from "@/TokenContext";
import { useDeleteUser, useGetUser } from "@/api/model";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { getApiErrorMessage } from "@/config/api-error";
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
  const queryClient = useQueryClient();
  const { data } = useGetUser({ fetcher: orvalFetcher });
  const { mutate, isPending, isError, error, reset } = useDeleteUser({ fetcher: orvalFetcher });
  const [, navigate] = useLocation();
  const [isPopUpOpen, setPopUpOpen] = useState(false);
  const [typedUsername, setTypedUsername] = useState("");
  const [, setToken] = useToken();

  const user = data?.data;

  const handleDelete = () => {
    mutate(undefined, {
      onSuccess: () => {
        queryClient.clear();
        setToken({ state: "LOGGED_OUT" });
        navigate("/login");
      },
    });
  };

  const openPopUp = () => {
    reset();
    setPopUpOpen(true);
    setTypedUsername("");
  };

  const closePopUp = () => {
    reset();
    setPopUpOpen(false);
    setTypedUsername("");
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
            <p className={styles.dialogIntro}>
              This action cannot be undone. Your account will be deleted and you will be signed out.
            </p>
            <p className={styles.dialogWarning}>
              If you administer a group, transfer ownership or dissolve it before deleting your account.
            </p>
            <label className={styles.dialogLabel} htmlFor="delete-account-username">
              Type your username to confirm
            </label>
            <input
              id="delete-account-username"
              autoComplete="off"
              value={typedUsername}
              onChange={(event) => {
                setTypedUsername(event.target.value);
                if (isError) reset();
              }}
            />
            {typedUsername !== user?.username && typedUsername !== "" && (
              <p className={styles.errorMessage}>Username doesn't match</p>
            )}
            {isError && (
              <p className={styles.errorMessage} role="alert">
                {getApiErrorMessage(error)}
              </p>
            )}
            <div className={styles.dialogActions}>
              <button
                className={styles.dangerButton}
                onClick={handleDelete}
                disabled={typedUsername !== user?.username || typedUsername === "" || isPending}
              >
                {isPending ? "Deleting..." : "Delete my account"}
              </button>
              <button className={styles.cancelButton} onClick={closePopUp} disabled={isPending}>
                Cancel
              </button>
            </div>
          </div>
        )}
      </main>
    </CommonLayout>
  );
};
