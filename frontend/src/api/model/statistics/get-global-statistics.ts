import { useQuery } from "@tanstack/react-query";
import type { UseQueryOptions } from "@tanstack/react-query";

import { GlobalStatisticsDTO } from "../../schemas";
import type { GlobalStatisticsDTO as GlobalStatisticsDTOType } from "../../schemas";

export class GlobalStatisticsApiError extends Error {
  constructor(
    readonly status: number,
    readonly info: unknown,
  ) {
    super(`No se pudieron cargar las estadísticas globales (HTTP ${status}).`);
  }
}

const getGlobalStatisticsUrl = () =>
  `${window._env_.baseApiUrl || import.meta.env.VITE_BASE_API_URL}/admin/statistics`;

const getGlobalStatistics = async (
  signal: AbortSignal,
  fetcher: typeof globalThis.fetch,
): Promise<GlobalStatisticsDTOType> => {
  const response = await fetcher(getGlobalStatisticsUrl(), { method: "GET", signal });
  const body = await response.text();
  const data: unknown = body ? JSON.parse(body) : undefined;

  if (!response.ok) {
    throw new GlobalStatisticsApiError(response.status, data);
  }

  return GlobalStatisticsDTO.parse(data);
};

type GlobalStatisticsQueryOptions = Omit<
  UseQueryOptions<GlobalStatisticsDTOType, GlobalStatisticsApiError>,
  "queryKey" | "queryFn"
>;

export const useGetGlobalStatistics = (options?: {
  fetcher?: typeof globalThis.fetch;
  query?: GlobalStatisticsQueryOptions;
}) =>
  useQuery({
    queryKey: [getGlobalStatisticsUrl()],
    queryFn: ({ signal }) => getGlobalStatistics(signal, options?.fetcher ?? fetch),
    ...options?.query,
  });
