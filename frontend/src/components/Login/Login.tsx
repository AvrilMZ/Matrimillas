import { Link } from "wouter";
import { z } from "zod";

import { UserLoginDTO } from "@/api/schemas";
import { AuthFooter, AuthHeader } from "@/components/AuthLayout/AuthLayout";
import { useRedirectionSearchParam } from "@/components/RedirectToLogin/useRedirectionParam";
import { useAppForm } from "@/config/use-app-form";

const LoginFormSchema = UserLoginDTO.extend({
    username: UserLoginDTO.shape.username.min(1, "Username must not be empty"),
    password: UserLoginDTO.shape.password.min(1, "Password must not be empty"),
    rememberMe: z.boolean(),
});

type LoginRequest = z.infer<typeof LoginFormSchema>;

type Props = {
    onSubmit: (value: LoginRequest) => void;
    submitError: Error | null;
};

/**
 * Contenido del login (título, formulario y links). El layout de pantalla dividida
 * lo pone AuthLayout en LoginScreen.
 */
export function Login({ onSubmit, submitError }: Props) {
    const returnToQuery = useRedirectionSearchParam();

    const formData = useAppForm({
        defaultValues: {
            username: "",
            password: "",
            rememberMe: false,
        },
        validators: {
            onChange: LoginFormSchema,
        },
        onSubmit: async ({ value }) => onSubmit(value),
    });

    return (
        <>
            <AuthHeader title="Log In" subtitle="Welcome back. Enter your details to continue." />

            <formData.AppForm>
                <formData.FormContainer extraError={submitError} submitLabel="Continue">
                    <formData.AppField name="username" children={(field) => <field.TextField label="Username" />} />
                    <formData.AppField name="password" children={(field) => <field.PasswordField label="Password" />} />
                    <formData.AppField
                        name="rememberMe"
                        children={(field) => (
                            <label>
                                <input
                                    type="checkbox"
                                    checked={field.state.value}
                                    onChange={(event) => field.handleChange(event.target.checked)}
                                />
                                Remember me
                            </label>
                        )}
                    />
                </formData.FormContainer>
            </formData.AppForm>

            <AuthFooter>
                <p>
                    <Link href="/forgot-password">Forgot your password?</Link>
                </p>
                <p>
                    New to Matrimillas? <Link href={`/signup${returnToQuery}`}>Create an account</Link>
                </p>
            </AuthFooter>
        </>
    );
}