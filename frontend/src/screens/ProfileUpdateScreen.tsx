import { useLocation } from "wouter";

import { useGetUser, useUpdateUser } from "@/api/model";
import { UserUpdateDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { getApiError } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./ProfileUpdateScreen.module.css";

export const ProfileUpdateScreen = () => {
  const [, navigate] = useLocation();
  const { data } = useGetUser({ fetcher: orvalFetcher });

  const user = data?.data;

  const { mutate, error } = useUpdateUser({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => navigate("/profile"),
    },
  });

  const formData = useAppForm({
    defaultValues: {
      displayName: user?.displayName ?? "",
      email: user?.email ?? "",
    },
    validators: {
      onChange: UserUpdateDTO.required(),
    },
    onSubmit: async ({ value }) =>
      mutate({
        data: {
          email: value.email,
          displayName: value.displayName,
        },
      }),
  });

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Account</p>
        <h1 className={styles.title}>Edit profile</h1>
        <p className={styles.username}>@{user?.username}</p>
        <section className={styles.formCard}>
          <formData.AppForm>
            <formData.FormContainer extraError={getApiError(error)}>
              <formData.AppField name="displayName" children={(field) => <field.TextField label="Display Name" />} />
              <formData.AppField name="email" children={(field) => <field.TextField label="Email" />} />
            </formData.FormContainer>
          </formData.AppForm>
          <button className={styles.cancelButton} onClick={() => navigate("/profile")}>
            Cancel
          </button>
        </section>
      </main>
    </CommonLayout>
  );
};
