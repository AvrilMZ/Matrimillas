import { z } from "zod";
import { Link } from "wouter";

import { UserLoginDTO } from "@/api/schemas";
import { useAppForm } from "@/config/use-app-form";

const LoginFormSchema = UserLoginDTO.extend({
  username: UserLoginDTO.shape.username.min(1, "Username must not be empty"),
  password: UserLoginDTO.shape.password.min(1, "Password must not be empty"),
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
    },
    validators: {
      onChange: LoginFormSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <>
      <h1>Log In</h1>
      <formData.AppForm>
        <formData.FormContainer extraError={submitError}>
          <formData.AppField name="username" children={(field) => <field.TextField label="Username" />} />
          <formData.AppField name="password" children={(field) => <field.PasswordField label="Password" />} />
        </formData.FormContainer>
      </formData.AppForm>

      <p>
        <Link href="/forgot-password">
          ¿Olvidaste tu contraseña?
        </Link>
      </p>
    </>
  );
}
