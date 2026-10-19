import { useQueries } from "@tanstack/react-query";
import { Link } from "wouter";

import { useGetGroups, useGetUser } from "@/api/model";
import { getTasksForGroup } from "@/api/model/tasks/get-tasks-for-group";
import { CommonLayout } from "@/components/CommonLayout/CommonLayout";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./MainScreen.module.css";

const TILE_CLASSES = [styles.tileAmber, styles.tileBlue, styles.tileGreen, styles.tileRose];

export const MainScreen = () => {
    const userQuery = useGetUser({ fetcher: orvalFetcher });
    const groupsQuery = useGetGroups({}, { fetcher: orvalFetcher });
    const groups = groupsQuery.data?.data ?? [];

    const taskQueries = useQueries({
        queries: groups.flatMap((group) =>
            group.id === undefined
                ? []
                : [
                    {
                        queryKey: ["dashboard-tasks", group.id],
                        queryFn: () => getTasksForGroup(group.id!, {}, undefined, orvalFetcher),
                    },
                ],
        ),
    });

    const tasks = taskQueries.flatMap((query) => query.data?.data ?? []);
    const activeTasks = tasks.filter((task) => task.status === "ACTIVE");
    const upcomingTasks = [...activeTasks]
        .sort((a, b) => a.dueDate.localeCompare(b.dueDate))
        .slice(0, 5);
    const dueThisWeek = activeTasks.filter((task) => getDue(task.dueDate).days <= 7).length;
    const completedTasks = tasks.filter((task) => task.status === "COMPLETED").length;

    const name = userQuery.data?.data.displayName || userQuery.data?.data.username;

    return (
        <CommonLayout>
            <main className={styles.container}>
                <header className={styles.header}>
                    <h1 className={styles.title}>
                        {getGreeting()}
                        {name ? `, ${name}` : ""}
                    </h1>
                    <p className={styles.description}>
                        {dueThisWeek === 0
                            ? "You have nothing due this week. Enjoy the calm."
                            : `You have ${dueThisWeek} ${dueThisWeek === 1 ? "task" : "tasks"} due this week across your groups.`}
                    </p>
                </header>

                <section className={styles.stats} aria-label="Workspace summary">
                    <article className={`${styles.statCard} ${styles.tileBlue}`}>
                        <span className={styles.statLabel}>Active groups</span>
                        <strong className={styles.statValue}>{groups.length}</strong>
                    </article>
                    <article className={`${styles.statCard} ${styles.tileAmber}`}>
                        <span className={styles.statLabel}>Due this week</span>
                        <strong className={styles.statValue}>{dueThisWeek}</strong>
                    </article>
                    <article className={`${styles.statCard} ${styles.tileGreen}`}>
                        <span className={styles.statLabel}>Completed tasks</span>
                        <strong className={styles.statValue}>{completedTasks}</strong>
                    </article>
                </section>

                <section className={styles.contentGrid}>
                    <div className={styles.panel}>
                        <div className={styles.panelHeader}>
                            <div>
                                <h2>Upcoming deadlines</h2>
                                <p>The next tasks to complete across your groups.</p>
                            </div>
                        </div>
                        {upcomingTasks.length === 0 ? (
                            <p className={styles.empty}>No upcoming tasks. You are all caught up.</p>
                        ) : (
                            <ul className={styles.taskList}>
                                {upcomingTasks.map((task) => {
                                    const due = getDue(task.dueDate);
                                    return (
                                        <li key={task.taskId} className={styles.taskRow}>
                      <span className={styles.taskInfo}>
                        <strong>{task.title}</strong>
                        <small>
                          {task.categoryName} · {task.priority} priority
                        </small>
                      </span>
                                            <time className={styles.duePill} data-state={due.state} dateTime={task.dueDate}>
                                                {due.label}
                                            </time>
                                        </li>
                                    );
                                })}
                            </ul>
                        )}
                    </div>

                    <div className={styles.panel}>
                        <div className={styles.panelHeader}>
                            <div>
                                <h2>Your groups</h2>
                                <p>Jump into a group or start a new one.</p>
                            </div>
                        </div>
                        <ul className={styles.tiles}>
                            {groups.map((group, index) => (
                                <li key={group.id}>
                                    <Link
                                        href={`/groups/${group.id}`}
                                        className={`${styles.tile} ${TILE_CLASSES[index % TILE_CLASSES.length]}`}
                                    >
                                        <span className={styles.tileName}>{group.name}</span>
                                        <span className={styles.tileArrow} aria-hidden="true">
                      →
                    </span>
                                    </Link>
                                </li>
                            ))}
                            <li>
                                <Link href="/groups/new" className={`${styles.tile} ${styles.tileNew}`}>
                                    <span className={styles.tileName}>Create group</span>
                                    <span className={styles.tileArrow} aria-hidden="true">
                    +
                  </span>
                                </Link>
                            </li>
                        </ul>
                    </div>
                </section>
            </main>
        </CommonLayout>
    );
};

function getGreeting() {
    const hour = new Date().getHours();
    if (hour < 12) return "Good morning";
    if (hour < 19) return "Good afternoon";
    return "Good evening";
}

// dueDate llega como "2026-10-19T00:00:00.000Z": se usa solo la parte de fecha
// para que la zona horaria local no la corra al día anterior.
function getDue(value: string) {
    const [y, m, d] = value.slice(0, 10).split("-").map(Number);
    const due = new Date(y, m - 1, d);
    const now = new Date();
    const today = new Date(now.getFullYear(), now.getMonth(), now.getDate());
    const days = Math.round((due.getTime() - today.getTime()) / 86_400_000);

    if (days < 0) return { days, state: "overdue", label: "Overdue" };
    if (days === 0) return { days, state: "soon", label: "Today" };
    if (days === 1) return { days, state: "soon", label: "Tomorrow" };
    return {
        days,
        state: days <= 7 ? "soon" : "later",
        label: due.toLocaleDateString(undefined, { month: "short", day: "numeric" }),
    };
}