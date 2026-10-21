import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmitAppealForm.module.css";

export type TaskEvidenceType = "IMAGE" | "VIDEO" | "DOCUMENT";

export type SubmissionValues = {
  comment: string;
  file?: File;
};

const ACCEPT_BY_EVIDENCE_TYPE: Record<TaskEvidenceType, string> = {
  IMAGE: "image/*",
  VIDEO: "video/*",
  DOCUMENT: ".pdf,.doc,.docx,.txt,.rtf,.xls,.xlsx",
};

const appealSchema = z
  .object({
    comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
    file: z.instanceof(File).or(z.undefined()),
  })
  .refine((data) => data.file !== undefined || data.comment.trim() !== "", {
    message: "Upload new evidence or write a comment",
    path: ["comment"],
  });

type TaskSubmitAppealFormProps = {
  evidenceType?: TaskEvidenceType | null;
  onSubmit: (values: SubmissionValues) => void;
  isSubmitting: boolean;
};

export const TaskSubmitAppealForm = ({ evidenceType, onSubmit, isSubmitting }: TaskSubmitAppealFormProps) => {
  const evidence = evidenceType ?? undefined;
  const formData = useAppForm({
    canSubmitWhenInvalid: true,
    defaultValues: {
      comment: "",
      file: undefined as File | undefined,
    },
    validators: {
      onChange: appealSchema,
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
          {evidence !== undefined && (
            <formData.AppField
              name="file"
              children={(field) => (
                <field.FileField label="New evidence file (optional):" accept={ACCEPT_BY_EVIDENCE_TYPE[evidence]} />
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
