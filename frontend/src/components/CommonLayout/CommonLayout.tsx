import React from "react";
import { Link } from "wouter";

import { useToken } from "@/TokenContext";
import { ErrorBoundary } from "@/components/ErrorBoundary/ErrorBoundary";
import { useRedirectionSearchParam } from "@/components/RedirectToLogin/useRedirectionParam";
import { ThemeToggle } from "@/components/ThemeToggle/ThemeToggle";

import styles from "./CommonLayout.module.css";

/**
 * Usuarios logueados: la navegación vive en DashboardShell (montado en Navigation),
 * así que acá solo se renderiza el contenido. Usuarios deslogueados: barra simple de login/signup.
 */
export const CommonLayout = ({ children }: React.PropsWithChildren) => {
    const [tokenState] = useToken();
    const loggedOut = tokenState.state === "LOGGED_OUT";

    return (
        <div className={styles.mainLayout}>
            {loggedOut && (
                <ul className={styles.topBar}>
                    <LoggedOutLinks />
                    <li>
                        <ThemeToggle />
                    </li>
                </ul>
            )}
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