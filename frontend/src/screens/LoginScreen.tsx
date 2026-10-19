import { useRef } from "react";

import { useToken } from "@/TokenContext";
import { useLogin } from "@/api/model";
import { TokenDTO } from "@/api/schemas";
import { AuthLayout } from "@/components/AuthLayout/AuthLayout";
import { Login } from "@/components/Login/Login";
import { getApiError } from "@/config/api-error";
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
        <AuthLayout>
            <Login
                onSubmit={({ rememberMe: shouldRemember, ...data }) => {
                    rememberMe.current = shouldRemember;
                    mutate({ data });
                }}
                submitError={getApiError(error)}
            />
        </AuthLayout>
    );
};