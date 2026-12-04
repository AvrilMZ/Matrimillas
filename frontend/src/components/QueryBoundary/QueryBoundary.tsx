import { UseQueryResult } from "@tanstack/react-query";
import { ReactNode } from "react";

import { getApiErrorMessage } from "@/config/api-error";

import styles from "./QueryBoundary.module.css";

type Props<T> = {
  query: UseQueryResult<T>;
  children: (data: T) => ReactNode;
};

/** Shows loading and error states for a `useQuery` result, and calls `children` once there is data */
export function QueryBoundary<T>({ query, children }: Props<T>) {
  if (query.isPending) {
    return <p className={styles.status}>Loading...</p>;
  }
  if (query.isError) {
    return (
      <p className={styles.error} role="alert">
        {getApiErrorMessage(query.error) || "Something went wrong."}
      </p>
    );
  }
  return <>{children(query.data)}</>;
}
