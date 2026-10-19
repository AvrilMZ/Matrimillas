import React from "react";

import { ThemeToggle } from "@/components/ThemeToggle/ThemeToggle";

import styles from "./AuthLayout.module.css";

// Datos de ejemplo, solo ilustrativos: muestran cómo se ve la app por dentro.
const SAMPLE_TASKS = [
    { title: "Cocinar", meta: "Tareas del hogar · High priority", priority: "HIGH", due: "Due today", dueState: "today" },
    { title: "Lavar los platos", meta: "Tareas del hogar · Medium priority", priority: "MEDIUM", due: "Due tomorrow", dueState: "soon" },
    { title: "Sacar la basura", meta: "Tareas del hogar · Low priority", priority: "LOW", due: "Due in 3 days", dueState: "later" },
] as const;

/**
 * Layout compartido de login y signup: panel de marca a la izquierda (banner en mobile)
 * y el formulario a la derecha. El contenido (título, form, links) va como children.
 */
export const AuthLayout = ({ children }: React.PropsWithChildren) => (
    <div className={styles.page}>
        <div className={styles.themeToggle}>
            <ThemeToggle />
        </div>

        <aside className={styles.panel}>
            <div className={styles.brand}>
        <span className={styles.logo} aria-hidden="true">
          M
        </span>
                <span className={styles.brandName}>Matrimillas</span>
            </div>

            <div className={styles.pitch}>
                <h2 className={styles.tagline}>Household tasks, shared fairly.</h2>
                <p className={styles.taglineText}>Create a group, assign chores and review what gets done.</p>
            </div>

            <div className={styles.preview} aria-hidden="true">
                {SAMPLE_TASKS.map((task) => (
                    <div key={task.title} className={styles.previewCard} data-priority={task.priority}>
                        <div className={styles.previewText}>
                            <p className={styles.previewTitle}>{task.title}</p>
                            <p className={styles.previewMeta}>{task.meta}</p>
                        </div>
                        <span className={styles.previewDue} data-state={task.dueState}>
              {task.due}
            </span>
                    </div>
                ))}
                <span className={styles.approved}>
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="round" strokeLinejoin="round">
            <polyline points="20 6 9 17 4 12" />
          </svg>
          Approved by a reviewer
        </span>
            </div>
        </aside>

        <main className={styles.formArea}>
            <div className={styles.card}>{children}</div>
        </main>
    </div>
);

export const AuthHeader = ({ title, subtitle }: { title: string; subtitle: string }) => (
    <header className={styles.header}>
        <h1 className={styles.title}>{title}</h1>
        <p className={styles.subtitle}>{subtitle}</p>
    </header>
);

export const AuthFooter = ({ children }: React.PropsWithChildren) => <footer className={styles.footer}>{children}</footer>;

export const AuthNotice = ({ children, variant = "info" }: React.PropsWithChildren<{ variant?: "info" | "danger" }>) => (
    <p className={variant === "danger" ? styles.noticeDanger : styles.notice}>{children}</p>
);