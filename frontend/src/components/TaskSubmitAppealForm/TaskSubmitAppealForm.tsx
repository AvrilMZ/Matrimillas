import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmitAppealForm.module.css";

export type TaskEvidenceType = "IMAGE" | "VIDEO" | "DOCUMENT";

export type SubmissionValues = {
  comment: string;
  files: File[];
};

const ACCEPT_BY_EVIDENCE_TYPE: Record<TaskEvidenceType, string> = {
  IMAGE: "image/*",
  VIDEO: "video/*",
  DOCUMENT: ".pdf,.doc,.docx,.txt,.rtf,.xls,.xlsx",
};

const appealSchema = z
  .object({
    comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
    files: z.array(z.instanceof(File)),
  })
  .refine((data) => data.files.length > 0 || data.comment.trim() !== "", {
    message: "Upload new evidence or write a comment",
    path: ["comment"],
  });

type TaskSubmitAppealFormProps = {
  evidenceTypes: TaskEvidenceType[];
  onSubmit: (values: SubmissionValues) => void;
  isSubmitting: boolean;
};

export const TaskSubmitAppealForm = ({ evidenceTypes, onSubmit, isSubmitting }: TaskSubmitAppealFormProps) => {
  const formData = useAppForm({
    canSubmitWhenInvalid: true,
    defaultValues: {
      comment: "",
      files: [] as File[],
    },
    validators: {
      onChange: appealSchema,
      onSubmit: appealSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <section className={styles.container}>
      <p className={styles.eyebrow}>Task submission</p>
      <h1 className={styles.title}>Request re-review</h1>
      <p className={styles.description}>Upload corrected evidence, explain why it should be accepted, or both.</p>
      <formData.AppForm>
        <formData.FormContainer extraError={null} submitLabel="Submit">
          {evidenceTypes.length > 0 && (
            <formData.AppField
              name="files"
              children={(field) => (
                <field.FileField
                  label="New evidence files (optional):"
                  accept={evidenceTypes.map((type) => ACCEPT_BY_EVIDENCE_TYPE[type]).join(",")}
                  multiple
                />
              )}
            />
          )}
          <formData.AppField
            name="comment"
            children={(field) => <field.TextField label="	Why should it be re-reviewed?" />}
          />
          {isSubmitting && <p className={styles.status}>Submitting...</p>}
        </formData.FormContainer>
      </formData.AppForm>
    </section>
  );
};
