import { z } from "zod";
import { useAppForm } from "@/config/use-app-form";

export const ForgotPasswordFormSchema = z.object({
    email: z.string().min(1, "Email must not be empty"),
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
            <h1>Forgot password</h1>
            <p>
                Enter your email address to request a password recovery link.
            </p>

            <formData.AppForm>
                <formData.FormContainer extraError={submitError}>
                    <formData.AppField
                        name="email"
                        children={(field) => <field.TextField label="Email" />}
                    />
                </formData.FormContainer>
            </formData.AppForm>
        </>
    );
};