import { useLocation } from "wouter";

import { useGetUser, useUpdateUser } from "@/api/model";
import { UserUpdateDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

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
      onChange: UserUpdateDTO,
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
      <h1>Edit Profile</h1>
      <p>@{user?.username}</p>
      <formData.AppForm>
        <formData.FormContainer extraError={error && new Error(error?.info?.title)}>
          <formData.AppField name="displayName" children={(field) => <field.TextField label="Display Name" />} />
          <formData.AppField name="email" children={(field) => <field.TextField label="Email" />} />
        </formData.FormContainer>
      </formData.AppForm>
      <button onClick={() => navigate("/profile")}>Cancel</button>
    </CommonLayout>
  );
};
