import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmissionForm.module.css";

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

const buildSubmissionSchema = (requiresEvidence: boolean) =>
  z.object({
    comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
    file: requiresEvidence
      ? z.instanceof(File, { message: "Evidence file is required" })
      : z.instanceof(File).optional(),
  });

type TaskSubmissionFormProps = {
  evidenceType?: TaskEvidenceType | null;
  onSubmit: (values: SubmissionValues) => void;
  isSubmitting: boolean;
};

export const TaskSubmissionForm = ({ evidenceType, onSubmit, isSubmitting }: TaskSubmissionFormProps) => {
  const evidence = evidenceType ?? undefined;
  const formData = useAppForm({
    canSubmitWhenInvalid: true,
    defaultValues: {
      comment: "",
      file: undefined as File | undefined,
    },
    validators: {
      onChange: buildSubmissionSchema(evidence !== undefined),
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <section className={styles.container}>
      <p className={styles.eyebrow}>Task submission</p>
      <h1 className={styles.title}>Submit task</h1>
      <p className={styles.description}>
        {evidence !== undefined ? "Provide the evidence requested for this task." : "Tell the reviewers how it went."}
      </p>
      <formData.AppForm>
        <formData.FormContainer extraError={null}>
          {evidence !== undefined && (
            <formData.AppField
              name="file"
              children={(field) => (
                <field.FileField label="Evidence file:" accept={ACCEPT_BY_EVIDENCE_TYPE[evidence]} />
              )}
            />
          )}
          <formData.AppField name="comment" children={(field) => <field.TextField label="Comment:" />} />
          {isSubmitting && <p className={styles.status}>Submitting...</p>}
        </formData.FormContainer>
      </formData.AppForm>
    </section>
  );
};
