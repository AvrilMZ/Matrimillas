import React from "react";
import { Link, useLocation } from "wouter";

import { ErrorBoundary } from "@/components/ErrorBoundary/ErrorBoundary";
import { useRedirectionSearchParam } from "@/components/RedirectToLogin/useRedirectionParam";
import { useToken } from "@/services/TokenContext";

import styles from "./CommonLayout.module.css";

export const CommonLayout = ({ children }: React.PropsWithChildren) => {
  const [tokenState] = useToken();

  return (
    <div className={styles.mainLayout}>
      <ul className={styles.topBar}>{tokenState.state === "LOGGED_OUT" ? <LoggedOutLinks /> : <LoggedInLinks />}</ul>
      <div className={styles.body}>
        <ErrorBoundary>{children}</ErrorBoundary>
      </div>
    </div>
  );
};

const LoggedOutLinks = () => {
  const returnToQuery = useRedirectionSearchParam();

  return (
    <>
      <li>
        <Link href={`/login${returnToQuery}`}>Log in</Link>
      </li>
      <li>
        <Link href={`/signup${returnToQuery}`}>Sign Up</Link>
      </li>
    </>
  );
};

const LoggedInLinks = () => {
  const [, setTokenState] = useToken();
  const [, setLocation] = useLocation();

  const logOut = () => {
    setTokenState({ state: "LOGGED_OUT" });
    setLocation("/");
  };

  return (
    <>
      <li>
        <Link href="/">Main Page</Link>
      </li>
      <li>Products</li>
      <li>
        <Link href="/brands">Brands</Link>
      </li>
      <li>
        <Link href="/profile">Profile</Link>
      </li>
      <li>
        <button onClick={logOut}>Log out</button>
      </li>
    </>
  );
};
