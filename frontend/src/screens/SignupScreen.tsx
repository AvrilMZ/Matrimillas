import { Link } from "wouter";

import { useToken } from "@/TokenContext";
import { useSignUp } from "@/api/model";
import { TokenDTO, UserCreateDTO } from "@/api/schemas";
import { AuthFooter, AuthHeader, AuthLayout } from "@/components/AuthLayout/AuthLayout";
import { useRedirectionSearchParam } from "@/components/RedirectToLogin/useRedirectionParam";
import { getApiError } from "@/config/api-error";
import { useAppForm } from "@/config/use-app-form";
import { orvalFetcher } from "@/orval-fetcher";

const SignupFormSchema = UserCreateDTO.extend({
  repeatPassword: UserCreateDTO.shape.password,
});

const today = () => new Date().toLocaleDateString("en-CA");

const SignupFormWithMatchingPasswordsSchema = SignupFormSchema.refine((data) => data.password === data.repeatPassword, {
  message: "Passwords do not match",
  path: ["repeatPassword"],
}).refine((data) => data.birthDate < today(), {
  message: "Birth date must be in the past",
  path: ["birthDate"],
});

export const SignupScreen = () => {
  const [, setToken] = useToken();
  const returnToQuery = useRedirectionSearchParam();
  const { mutate, error } = useSignUp({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (response) =>
        setToken({ state: "LOGGED_IN", tokens: TokenDTO.parse(response.data), rememberMe: true }),
    },
  });

  const formData = useAppForm({
    defaultValues: {
      email: "",
      username: "",
      password: "",
      displayName: "",
      repeatPassword: "",
      birthDate: "",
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
          birthDate: value.birthDate,
        },
      }),
  });

  return (
    <AuthLayout>
      <AuthHeader title="Sign Up" subtitle="Create your account and start organizing tasks with your group." />

      <formData.AppForm>
        <formData.FormContainer extraError={getApiError(error)} submitLabel="Create account">
          <formData.AppField name="email" children={(field) => <field.TextField label="Email" />} />
          <formData.AppField name="username" children={(field) => <field.TextField label="Username" />} />
          <formData.AppField name="password" children={(field) => <field.PasswordField label="Password" />} />
          <formData.AppField
            name="repeatPassword"
            children={(field) => <field.PasswordField label="Repeat password" />}
          />
          <formData.AppField name="displayName" children={(field) => <field.TextField label="Display Name" />} />
          <formData.AppField name="birthDate" children={(field) => <field.DateField label="Birth Date" />} />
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
