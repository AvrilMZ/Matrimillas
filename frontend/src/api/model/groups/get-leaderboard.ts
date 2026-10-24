import { useQuery } from "@tanstack/react-query";
import type { QueryClient, QueryFunction, UseQueryOptions, UseQueryResult } from "@tanstack/react-query";

export type LeaderboardEntryDTO = {
  position: number;
  displayName: string;
  points: number;
  currentUser: boolean;
};

export type getLeaderboardResponse200 = {
  data: LeaderboardEntryDTO[];
  status: 200;
  headers: Headers;
};

export type getLeaderboardResponseError = {
  data: unknown;
  status: number;
  headers: Headers;
};

export const getGetLeaderboardUrl = (groupId: number) =>
  `${window._env_.baseApiUrl || import.meta.env.VITE_BASE_API_URL}/groups/${groupId}/leaderboard`;

export const getLeaderboard = async (
  groupId: number,
  options?: RequestInit,
  fetchFn?: typeof globalThis.fetch,
): Promise<getLeaderboardResponse200> => {
  const res = await (fetchFn ?? fetch)(getGetLeaderboardUrl(groupId), {
    ...options,
    method: "GET",
  });

  const body = [204, 205, 304].includes(res.status) ? null : await res.text();
  if (!res.ok) {
    const err: globalThis.Error & { info?: getLeaderboardResponseError["data"]; status?: number } =
      new globalThis.Error();
    err.info = body ? JSON.parse(body) : {};
    err.status = res.status;
    throw err;
  }

  const data: getLeaderboardResponse200["data"] = body ? JSON.parse(body) : [];
  return { data, status: res.status, headers: res.headers } as getLeaderboardResponse200;
};

export const getGetLeaderboardQueryKey = (groupId: number) => [getGetLeaderboardUrl(groupId)] as const;

export const getGetLeaderboardQueryOptions = <
  TData = Awaited<ReturnType<typeof getLeaderboard>>,
  TError = globalThis.Error & { info?: unknown; status?: number },
>(
  groupId: number,
  options?: {
    query?: Partial<UseQueryOptions<Awaited<ReturnType<typeof getLeaderboard>>, TError, TData>>;
    fetch?: RequestInit;
    fetcher?: typeof globalThis.fetch;
  },
) => {
  const { query: queryOptions, fetch: fetchOptions, fetcher: fetcherFn } = options ?? {};
  const queryKey = queryOptions?.queryKey ?? getGetLeaderboardQueryKey(groupId);

  const queryFn: QueryFunction<Awaited<ReturnType<typeof getLeaderboard>>> = ({ signal }) =>
    getLeaderboard(groupId, { signal, ...fetchOptions }, fetcherFn);

  return {
    queryKey,
    queryFn,
    enabled: groupId !== null && groupId !== undefined,
    ...queryOptions,
  } as UseQueryOptions<Awaited<ReturnType<typeof getLeaderboard>>, TError, TData>;
};

export type GetLeaderboardQueryResult = NonNullable<Awaited<ReturnType<typeof getLeaderboard>>>;
export type GetLeaderboardQueryError = globalThis.Error & { info?: unknown; status?: number };

export function useGetLeaderboard<
  TData = Awaited<ReturnType<typeof getLeaderboard>>,
  TError = globalThis.Error & { info?: unknown; status?: number },
>(
  groupId: number,
  options?: {
    query?: Partial<UseQueryOptions<Awaited<ReturnType<typeof getLeaderboard>>, TError, TData>>;
    fetch?: RequestInit;
    fetcher?: typeof globalThis.fetch;
  },
  queryClient?: QueryClient,
): UseQueryResult<TData, TError> {
  return useQuery(getGetLeaderboardQueryOptions(groupId, options), queryClient);
}
