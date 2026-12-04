import { z } from "zod";

import { useAppForm } from "@/config/use-app-form";

import styles from "./TaskSubmissions.module.css";

type SubmissionReviewFormProps = {
  onSubmit: (values: { result: "APPROVED" | "REJECTED"; comment: string }) => void;
  isSubmitting: boolean;
};

const ReviewFormSchema = z.object({
  result: z.enum(["APPROVED", "REJECTED"]),
  comment: z.string().max(1000, "Comment cannot exceed 1000 characters"),
});

export const SubmissionReviewForm = ({ onSubmit, isSubmitting }: SubmissionReviewFormProps) => {
  const formData = useAppForm({
    defaultValues: {
      result: "APPROVED" as "APPROVED" | "REJECTED",
      comment: "",
    },
    validators: { onChange: ReviewFormSchema },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <formData.AppForm>
      <formData.FormContainer extraError={null}>
        <formData.AppField
          name="result"
          children={(field) => (
            <field.SelectField
              label="Decision:"
              options={[
                { value: "APPROVED", label: "Approve" },
                { value: "REJECTED", label: "Reject" },
              ]}
            />
          )}
        />
        <formData.AppField name="comment" children={(field) => <field.TextField label="Comment:" />} />
        {isSubmitting && <p className={styles.status}>Sending review...</p>}
      </formData.FormContainer>
    </formData.AppForm>
  );
};
