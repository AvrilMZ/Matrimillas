import { useState } from "react";
import { Link, useLocation, useSearch } from "wouter";

import { useToken } from "@/TokenContext";
import { TokenDTO } from "@/api/schemas";
import { AuthFooter, AuthHeader, AuthLayout, AuthNotice } from "@/components/AuthLayout/AuthLayout";
import { ResetPassword, ResetPasswordFormValues } from "@/components/ResetPassword/ResetPassword";
import { orvalFetcher } from "@/orval-fetcher";

export const ResetPasswordScreen = () => {
  const [, setToken] = useToken();
  const [, navigate] = useLocation();
  const searchString = useSearch();
  const params = new URLSearchParams(searchString);
  const tokenFromUrl = params.get("token") || "";

  const [submitError, setSubmitError] = useState<Error | null>(null);

  const handleSubmit = async (values: ResetPasswordFormValues) => {
    try {
      setSubmitError(null);

      const response = await orvalFetcher("/api/users/reset-password", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          token: tokenFromUrl,
          password: values.password,
          repeatPassword: values.repeatPassword,
        }),
      });

      if (!response.ok) {
        const errorData = (await response.json().catch(() => null)) as {
          title?: string;
          detail?: string;
          errors?: { reason?: string }[];
        } | null;
        const reason = errorData?.errors?.[0]?.reason;
        setSubmitError(
          new Error(reason ?? errorData?.detail ?? errorData?.title ?? "Failed to reset password"),
        );
        return;
      }

      const data = (await response.json().catch(() => null)) as unknown;
      if (data) {
        const tokens = TokenDTO.parse(data);
        setToken({ state: "LOGGED_IN", tokens, rememberMe: false });
        navigate("/");
      } else {
        navigate("/login");
      }
    } catch {
      setSubmitError(new Error("The link has expired or is invalid"));
    }
  };

  if (!tokenFromUrl) {
    return (
      <AuthLayout>
        <AuthHeader title="Reset password" subtitle="This recovery link can't be used." />
        <AuthNotice variant="danger">Reset token was not provided or is invalid.</AuthNotice>
        <AuthFooter>
          <p>
            <Link href="/forgot-password">Request a new link</Link>
          </p>
          <p>
            Back to <Link href="/login">Log in</Link>
          </p>
        </AuthFooter>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout>
      <ResetPassword onSubmit={handleSubmit} submitError={submitError} />
    </AuthLayout>
  );
};
