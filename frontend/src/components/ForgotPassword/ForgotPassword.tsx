import { Link } from "wouter";
import { z } from "zod";

import { AuthFooter, AuthHeader } from "@/components/AuthLayout/AuthLayout";
import { useAppForm } from "@/config/use-app-form";

export const ForgotPasswordFormSchema = z.object({
  email: z.email("Enter a valid email address"),
});

export type ForgotPasswordRequest = z.infer<typeof ForgotPasswordFormSchema>;

type Props = {
  onSubmit: (value: ForgotPasswordRequest) => void;
  submitError: Error | null;
};

export const ForgotPassword = ({ onSubmit, submitError }: Props) => {
  const formData = useAppForm({
    defaultValues: {
      email: "",
    },
    validators: {
      onChange: ForgotPasswordFormSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <>
      <AuthHeader title="Forgot password" subtitle="Enter your email and we'll send you a recovery link." />

      <formData.AppForm>
        <formData.FormContainer extraError={submitError} submitLabel="Send recovery link">
          <formData.AppField name="email" children={(field) => <field.TextField label="Email" />} />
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
