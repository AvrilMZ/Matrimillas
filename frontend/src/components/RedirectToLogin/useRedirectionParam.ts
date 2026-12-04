import { useSearchParams } from "wouter";

export const useRedirectionSearchParam = () => {
  const [queryParams] = useSearchParams();
  const returnTo = queryParams.get("returnTo");
  return returnTo ? `?returnTo=${returnTo}` : "";
};
