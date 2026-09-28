import { useMutation } from "@tanstack/react-query";

import { BASE_API_URL } from "@/config/app-query-client";
import { AuthResponseSchema } from "@/models/Login";
import { SignupRequest } from "@/models/Register";
import { useToken } from "@/services/TokenContext";

export function useSignup() {
    const [, setToken] = useToken();

    return useMutation({
        mutationFn: async (req: SignupRequest) => {
            const response = await fetch(
                BASE_API_URL + "/users",
                {
                    method: "POST",
                    headers: {
                        Accept: "application/json",
                        "Content-Type": "application/json",
                    },
                    body: JSON.stringify(req),
                }
            );

            if (!response.ok) {
                if (response.status === 409) {
                    throw new Error("Username or email is already registered");
                }

                throw new Error(
                    `Failed with status ${response.status}: ${await response.text()}`
                );
            }

            const tokens = AuthResponseSchema.parse(
                await response.json()
            );

            setToken({
                state: "LOGGED_IN",
                tokens,
            });
        },
    });
}