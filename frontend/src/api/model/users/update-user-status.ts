import { useMutation } from "@tanstack/react-query";
import type { UseMutationOptions } from "@tanstack/react-query";

type UserStatus = "ACTIVE" | "SUSPENDED";

type UpdateUserStatusVariables = {
  username: string;
  status: UserStatus;
};

type ApiError = Error & {
  info?: unknown;
  status?: number;
};

export const updateUserStatus = async (
  { username, status }: UpdateUserStatusVariables,
  fetcher: typeof globalThis.fetch = fetch,
) => {
  const response = await fetcher(
    `${window._env_.baseApiUrl || import.meta.env.VITE_BASE_API_URL}/admin/users/${encodeURIComponent(username)}/status`,
    {
      method: "PATCH",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ status }),
    },
  );

  if (!response.ok) {
    const body = await response.text();
    const error: ApiError = new Error();
    error.info = body ? JSON.parse(body) : undefined;
    error.status = response.status;
    throw error;
  }
};

export const useUpdateUserStatus = ({
  fetcher,
  mutation,
}: {
  fetcher?: typeof globalThis.fetch;
  mutation?: UseMutationOptions<void, ApiError, UpdateUserStatusVariables>;
} = {}) =>
  useMutation({
    ...mutation,
    mutationFn: (variables: UpdateUserStatusVariables) => updateUserStatus(variables, fetcher),
  });
