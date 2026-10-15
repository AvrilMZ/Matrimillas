import { z } from "zod";
import { Link } from "wouter";

import { UserLoginDTO } from "@/api/schemas";
import { useAppForm } from "@/config/use-app-form";

import styles from "./Login.module.css";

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

export function Login({ onSubmit, submitError }: Props) {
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
    <main className={styles.container}>
      <h1 className={styles.title}>Log In</h1>
      <formData.AppForm>
        <formData.FormContainer extraError={submitError}>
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
                Remind me
              </label>
            )}
          />
        </formData.FormContainer>
      </formData.AppForm>

      <p>
        <Link href="/forgot-password">
          ¿Olvidaste tu contraseña?
        </Link>
      </p>
    </main>
  );
}
