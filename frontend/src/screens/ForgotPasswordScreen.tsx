import { useState } from "react";
import { Link } from "wouter";

import { useForgotPassword } from "@/api/model";
import { AuthFooter, AuthHeader, AuthLayout, AuthNotice } from "@/components/AuthLayout/AuthLayout";
import { ForgotPassword } from "@/components/ForgotPassword/ForgotPassword";
import { getApiError } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

export const ForgotPasswordScreen = () => {
  const [sentTo, setSentTo] = useState<string | null>(null);

  const { mutate, error } = useForgotPassword({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (_response, variables) => setSentTo(variables.data.email),
    },
  });

  if (sentTo) {
    return (
      <AuthLayout>
        <AuthHeader title="Check your email" subtitle="We've sent you a link to reset your password." />
        <AuthNotice>
          We've sent a recovery link to <strong>{sentTo}</strong>. The link expires in a few minutes.
        </AuthNotice>
        <AuthFooter>
          <p>
            Back to <Link href="/login">Log in</Link>
          </p>
        </AuthFooter>
      </AuthLayout>
    );
  }

  return (
    <AuthLayout>
      <ForgotPassword
        onSubmit={(data) => mutate({ data })}
        submitError={getApiError(error)}
      />
    </AuthLayout>
  );
};
