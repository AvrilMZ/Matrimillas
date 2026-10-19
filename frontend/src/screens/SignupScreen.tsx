import { Link } from "wouter";
import { z } from "zod";

import { useToken } from "@/TokenContext";
import { useSignUp } from "@/api/model";
import { TokenDTO, UserCreateDTO } from "@/api/schemas";
import { AuthFooter, AuthHeader, AuthLayout } from "@/components/AuthLayout/AuthLayout";
import { useRedirectionSearchParam } from "@/components/RedirectToLogin/useRedirectionParam";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

const SignupFormSchema = UserCreateDTO.extend({
  repeatPassword: UserCreateDTO.shape.password,
  role: z.string(),
});

const SignupFormWithMatchingPasswordsSchema = SignupFormSchema.refine((data) => data.password === data.repeatPassword, {
  message: "Passwords do not match",
  path: ["repeatPassword"],
});

export const SignupScreen = () => {
  const [, setToken] = useToken();
  const returnToQuery = useRedirectionSearchParam();
  const { mutate, error } = useSignUp({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (response) =>
          setToken({ state: "LOGGED_IN", tokens: TokenDTO.parse(response.data), rememberMe: false }),
    },
  });

  const formData = useAppForm({
    defaultValues: {
      email: "",
      username: "",
      password: "",
      displayName: "",
      repeatPassword: "",
      role: "USER",
    },
    validators: {
      onChange: SignupFormWithMatchingPasswordsSchema,
    },
    onSubmit: async ({ value }) =>
        mutate({
          data: {
            email: value.email,
            username: value.username,
            displayName: value.displayName,
            password: value.password,
          },
        }),
  });

  return (
      <AuthLayout>
        <AuthHeader title="Sign Up" subtitle="Create your account and start organizing tasks with your group." />

        <formData.AppForm>
          <formData.FormContainer extraError={error && new Error(error?.info?.title)} submitLabel="Create account">
            <formData.AppField name="email" children={(field) => <field.TextField label="Email" />} />
            <formData.AppField name="username" children={(field) => <field.TextField label="Username" />} />
            <formData.AppField name="password" children={(field) => <field.PasswordField label="Password" />} />
            <formData.AppField
                name="repeatPassword"
                children={(field) => <field.PasswordField label="Repeat password" />}
            />
            <formData.AppField name="displayName" children={(field) => <field.TextField label="Display Name" />} />
            <formData.AppField
                name="role"
                children={(field) => (
                    <label>
                      <input
                          type="checkbox"
                          checked={field.state.value === "ADMIN"}
                          onChange={() => field.handleChange(field.state.value === "ADMIN" ? "USER" : "ADMIN")}
                      />
                      Admin
                    </label>
                )}
            />
          </formData.FormContainer>
        </formData.AppForm>

        <AuthFooter>
          <p>
            Already have an account? <Link href={`/login${returnToQuery}`}>Log in</Link>
          </p>
        </AuthFooter>
      </AuthLayout>
  );
};