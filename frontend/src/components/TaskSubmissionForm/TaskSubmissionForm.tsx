import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmissionForm.module.css";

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

const buildSubmissionSchema = (requiresEvidence: boolean) =>
  z.object({
    comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
    files: requiresEvidence
        ? z.array(z.instanceof(File)).min(1, "Evidence file is required")
        : z.array(z.instanceof(File)),
  });

type TaskSubmissionFormProps = {
  evidenceTypes: TaskEvidenceType[];
  evidenceRequired: boolean;
  onSubmit: (values: SubmissionValues) => void;
  isSubmitting: boolean;
};

export const TaskSubmissionForm = ({ evidenceTypes, evidenceRequired, onSubmit, isSubmitting }: TaskSubmissionFormProps) => {
  const formData = useAppForm({
    canSubmitWhenInvalid: true,
    defaultValues: {
      comment: "",
      files: [] as File[],
    },
    validators: {
      onChange: buildSubmissionSchema(evidenceRequired),
      onSubmit: buildSubmissionSchema(evidenceRequired),
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <section className={styles.container}>
      <p className={styles.eyebrow}>Task submission</p>
      <h1 className={styles.title}>Submit task</h1>
      <p className={styles.description}>
        {evidenceTypes.length > 0 ? "Provide the evidence requested for this task." : "Tell the reviewers how it went."}
      </p>
      <formData.AppForm>
        <formData.FormContainer extraError={null}>
            {evidenceTypes.length > 0 && (
            <formData.AppField
                name="files"
              children={(field) => (
                  <field.FileField
                    label="Evidence files:"
                    accept={evidenceTypes.map((type) => ACCEPT_BY_EVIDENCE_TYPE[type]).join(",")}
                    multiple
                  />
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
