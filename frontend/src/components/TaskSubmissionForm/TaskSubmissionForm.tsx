import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmissionForm.module.css";

const SubmissionFormSchema = z.object({
  evidenceType: z.enum(["IMAGE", "VIDEO", "DOCUMENT", "NONE"]),
  evidenceUrl: z.string().min(1, "Evidence URL is required"),
  comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
});

type TaskSubmissionFormProps = {
  evidenceType: "IMAGE" | "VIDEO" | "DOCUMENT" | "NONE";
  onSubmit: (values: {
    evidenceType: "IMAGE" | "VIDEO" | "DOCUMENT" | "NONE";
    evidenceUrl: string;
    comment: string;
  }) => void;
  isSubmitting: boolean;
};

export const TaskSubmissionForm = ({ evidenceType, onSubmit, isSubmitting }: TaskSubmissionFormProps) => {
  const formData = useAppForm({
    defaultValues: {
      evidenceType,
      evidenceUrl: "",
      comment: "",
    },
    validators: {
      onChange: SubmissionFormSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <section className={styles.container}>
      <p className={styles.eyebrow}>Task submission</p>
      <h1 className={styles.title}>Submit task</h1>
      <p className={styles.description}>Provide the evidence requested for this task.</p>
      <formData.AppForm>
        <formData.FormContainer extraError={null}>
          <formData.AppField
            name="evidenceType"
            children={(field) => (
              <field.SelectField
                label="Evidence type:"
                options={[{ value: evidenceType, label: evidenceType }]}
              />
            )}
          />
          <formData.AppField
            name="evidenceUrl"
            children={(field) => <field.TextField label="Evidence URL:" />}
          />
          <formData.AppField
            name="comment"
            children={(field) => <field.TextField label="Comment:" />}
          />
          {isSubmitting && <p className={styles.status}>Submitting...</p>}
        </formData.FormContainer>
      </formData.AppForm>
    </section>
  );
};