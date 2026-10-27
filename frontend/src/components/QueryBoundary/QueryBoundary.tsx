import { UseQueryResult } from "@tanstack/react-query";
import { ReactNode } from "react";

import { getApiErrorMessage } from "@/config/api-error";

type Props<T> = {
  query: UseQueryResult<T>;
  children: (data: T) => ReactNode;
};

/** Shows loading and error states for a `useQuery` result, and calls `children` once there is data */
export function QueryBoundary<T>({ query, children }: Props<T>) {
  if (query.isPending) {
    return <p>Loading...</p>;
  }
  if (query.isError) {
    return <p>Something went wrong: {getApiErrorMessage(query.error)}</p>;
  }
  return <>{children(query.data)}</>;
}
