import { Link } from "wouter";
import { z } from "zod";

import { AuthFooter, AuthHeader } from "@/components/AuthLayout/AuthLayout";
import { useAppForm } from "@/config/use-app-form";

export const ResetPasswordFormSchema = z
  .object({
    password: z
      .string()
      .min(6, "Must be at least 6 characters")
      .max(50, "Must be at most 50 characters")
      .regex(
        /^(?=.*[A-Z])(?=.*[a-z])(?=.*[0-9])(?=.*[*$_]).+$/,
        "Must contain uppercase, lowercase, number, and one of: *, $, _",
      ),
    confirmPassword: z.string().min(1, "Please confirm your password"),
  })
  .refine((data) => data.password === data.confirmPassword, {
    message: "Passwords do not match",
    path: ["confirmPassword"],
  });

export type ResetPasswordFormValues = z.infer<typeof ResetPasswordFormSchema>;

type Props = {
  onSubmit: (values: ResetPasswordFormValues) => void;
  submitError: Error | null;
};

export const ResetPassword = ({ onSubmit, submitError }: Props) => {
  const formData = useAppForm({
    defaultValues: {
      password: "",
      confirmPassword: "",
    },
    validators: {
      onChange: ResetPasswordFormSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <>
      <AuthHeader title="Reset password" subtitle="Choose a new password for your account." />

      <formData.AppForm>
        <formData.FormContainer extraError={submitError} submitLabel="Reset password">
          <formData.AppField name="password" children={(field) => <field.PasswordField label="New password" />} />
          <formData.AppField
            name="confirmPassword"
            children={(field) => <field.PasswordField label="Confirm password" />}
          />
        </formData.FormContainer>
      </formData.AppForm>

      <AuthFooter>
        <p>
          Remember your password? <Link href="/login">Log in</Link>
        </p>
      </AuthFooter>
    </>
  );
};
