import { Redirect, useLocation, useSearchParams } from "wouter";

export const RedirectToSignup = () => {
  const [location] = useLocation();
  if (location === "/") {
    return <Redirect href={`/signup`} />;
  }

  const returnTo = encodeURIComponent(location.slice(1));
  return <Redirect href={`/signup?returnTo=${returnTo}`} />;
};

export const RedirectToDefaultPage = () => {
  const [queryParams] = useSearchParams();
  const returnTo = queryParams.get("returnTo");
  if (returnTo) {
    return <Redirect href={`/${returnTo}`} />;
  }

  return <Redirect href="/" />;
};
