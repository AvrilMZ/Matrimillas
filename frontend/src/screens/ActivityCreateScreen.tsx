import { useLocation, useParams } from "wouter";
import { z } from "zod";

import { useCreate, useGetUser } from "@/api/model";
import { ActivityCreateDTO, ActivityDTO } from "@/api/schemas";
import { Catalog } from "@/components/ActivityCatalog/ActivityCatalog";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

const ActivityFormSchema = ActivityCreateDTO.extend({
  name: z.string().min(1, "Name is required"),
  description: z.string(),
  deadline: z.iso.date("Deadline is required"),
});

export const ActivityCreateScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();
  const { data } = useGetUser({ fetcher: orvalFetcher });

  const user = data?.data;

  const { mutate, error } = useCreate({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => navigate(`/groups/${id}`),
    },
  });

  const formData = useAppForm({
    defaultValues: {
      name: "",
      description: "",
      deadline: "",
    },
    validators: {
      onChange: ActivityFormSchema,
    },
    onSubmit: async ({ value }) =>
      mutate({
        groupId: Number(id),
        data: {
          name: value.name,
          description: value.description,
          deadline: value.deadline,
        },
        params: { username: user?.username ?? "" },
      }),
  });

  const fillForm = (activity: ActivityDTO) => {
    formData.setFieldValue("name", activity.name ?? "");
    formData.setFieldValue("description", activity.description ?? "");
  };

  return (
    <CommonLayout>
      <h1>Create new activity</h1>
      <h2>Predefined activities</h2>
      <Catalog onSelect={fillForm}></Catalog>
      <h2>New activity</h2>
      <formData.AppForm>
        <formData.FormContainer
          extraError={error && new Error(typeof error.info === "string" ? error.info : error.info?.title)}
        >
          <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
          <formData.AppField name="description" children={(field) => <field.TextField label="Description:" />} />
          <formData.AppField name="deadline" children={(field) => <field.DateField label="Deadline:" />} />
        </formData.FormContainer>
      </formData.AppForm>
      <button onClick={() => navigate(`/groups/${id}`)}>Cancel</button>
    </CommonLayout>
  );
};
