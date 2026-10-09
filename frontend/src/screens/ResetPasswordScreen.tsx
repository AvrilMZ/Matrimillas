import { useState } from "react";
import { useLocation, useSearch } from "wouter";
import { useToken } from "@/TokenContext";
import { TokenDTO } from "@/api/schemas";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import {
    ResetPassword,
    ResetPasswordFormValues,
} from "@/components/ResetPassword/ResetPassword";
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
                }),
            });

            if (!response.ok) {
                const errorData = (await response.json().catch(() => null)) as {
                    title?: string;
                    detail?: string;
                } | null;
                setSubmitError(
                    new Error(
                        errorData?.title ??
                        errorData?.detail ??
                        "Failed to reset password"
                    )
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
            <CommonLayout>
                <p className="text-red-500">
                    Reset token was not provided or is invalid.
                </p>
            </CommonLayout>
        );
    }

    return (
        <CommonLayout>
            <ResetPassword onSubmit={handleSubmit} submitError={submitError} />
        </CommonLayout>
    );
};