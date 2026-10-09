import { useRef } from "react";

import { useToken } from "@/TokenContext";
import { useLogin } from "@/api/model";
import { TokenDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { Login } from "@/components/Login/Login";
import { orvalFetcher } from "@/orval-fetcher";

export const LoginScreen = () => {
  const [, setToken] = useToken();
  const rememberMe = useRef(false);
  const { mutate, error } = useLogin({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: (response) =>
        setToken({
          state: "LOGGED_IN",
          tokens: TokenDTO.parse(response.data),
          rememberMe: rememberMe.current,
        }),
    },
  });

  console.log(error?.info);

  return (
    <CommonLayout>
      <Login
        onSubmit={({ rememberMe: shouldRemember, ...data }) => {
          rememberMe.current = shouldRemember;
          mutate({ data });
        }}
        submitError={error && new Error(error?.info?.title)}
      />
    </CommonLayout>
  );
};
