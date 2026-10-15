import { useLocation, useParams } from "wouter";
import { z } from "zod";

import { useCreate } from "@/api/model";
import { ActivityCreateDTO, ActivityDTO } from "@/api/schemas";
import { Catalog } from "@/components/ActivityCatalog/ActivityCatalog";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./ActivityCreateScreen.module.css";

const ActivityFormSchema = ActivityCreateDTO.extend({
  name: z.string().min(1, "Name is required"),
  description: z.string(),
  deadline: z.iso.date("Deadline is required"),
});

export const ActivityCreateScreen = () => {
  const [, navigate] = useLocation();
  const { id } = useParams();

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
      }),
  });

  const fillForm = (activity: ActivityDTO) => {
    formData.setFieldValue("name", activity.name ?? "");
    formData.setFieldValue("description", activity.description ?? "");
  };

  return (
    <CommonLayout>
      <main className={styles.container}>
        <p className={styles.eyebrow}>Group activity</p>
        <h1 className={styles.title}>Create new activity</h1>
        <section className={styles.catalogSection}>
          <h2 className={styles.sectionTitle}>Predefined activities</h2>
          <Catalog onSelect={fillForm}></Catalog>
        </section>
        <section className={styles.formSection}>
          <h2 className={styles.sectionTitle}>New activity</h2>
          <formData.AppForm>
            <formData.FormContainer
              extraError={error && new Error(typeof error.info === "string" ? error.info : error.info?.title)}
            >
              <formData.AppField name="name" children={(field) => <field.TextField label="Name:" />} />
              <formData.AppField name="description" children={(field) => <field.TextField label="Description:" />} />
              <formData.AppField name="deadline" children={(field) => <field.DateField label="Deadline:" />} />
            </formData.FormContainer>
          </formData.AppForm>
          <button className={styles.cancelButton} onClick={() => navigate(`/groups/${id}`)}>
            Cancel
          </button>
        </section>
      </main>
    </CommonLayout>
  );
};
