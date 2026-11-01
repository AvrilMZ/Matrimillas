import React from "react";
import { Link, useLocation } from "wouter";

import { useToken } from "@/TokenContext";
import { useGetGroups, useGetMembers, useGetUser } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import { ThemeToggle } from "../ThemeToggle/ThemeToggle";
import styles from "./DashboardShell.module.css";

type Tab = { label: string; href: string; active: boolean };

const ICONS = {
  home: (
    <>
      <path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z" />
      <polyline points="9 22 9 12 15 12 15 22" />
    </>
  ),
  plus: (
    <>
      <line x1="12" y1="5" x2="12" y2="19" />
      <line x1="5" y1="12" x2="19" y2="12" />
    </>
  ),
  user: (
    <>
      <path d="M20 21v-2a4 4 0 0 0-4-4H8a4 4 0 0 0-4 4v2" />
      <circle cx="12" cy="7" r="4" />
    </>
  ),
  chart: (
    <>
      <line x1="4" y1="19" x2="20" y2="19" />
      <rect x="6" y="11" width="3" height="6" rx="1" />
      <rect x="11" y="7" width="3" height="10" rx="1" />
      <rect x="16" y="4" width="3" height="13" rx="1" />
    </>
  ),
  logout: (
    <>
      <path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4" />
      <polyline points="16 17 21 12 16 7" />
      <line x1="21" y1="12" x2="9" y2="12" />
    </>
  ),
} as const;

const Icon = ({ name }: { name: keyof typeof ICONS }) => (
  <svg
    className={styles.icon}
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    strokeWidth="2"
    strokeLinecap="round"
    strokeLinejoin="round"
    aria-hidden="true"
  >
    {ICONS[name]}
  </svg>
);

/**
 * Layout persistente para usuarios logueados: sidebar con secciones (izquierda) y
 * barra superior con pestañas contextuales al grupo actual. Se monta una sola vez
 * en Navigation, así que no se desmonta al cambiar de pantalla.
 */
export const DashboardShell = ({ children }: React.PropsWithChildren) => {
  const [location] = useLocation();
  const [, setTokenState] = useToken();

  // El grupo activo sale de la URL: /groups/:id, /groups/:id/members, /groups/:id/tasks/...
  const match = location.match(/^\/groups\/(\d+)(?:\/|$)/);
  const activeGroupId = match ? Number(match[1]) : undefined;

  const groupsQuery = useGetGroups({}, { fetcher: orvalFetcher });
  const groups = groupsQuery.data?.data ?? [];
  const activeGroup = groups.find((group) => group.id === activeGroupId);

  // Mismas queries (misma key) que usan las pantallas, así que React Query las comparte.
  const userQuery = useGetUser({ fetcher: orvalFetcher });
  const membersQuery = useGetMembers(activeGroupId ?? 0, {
    fetcher: orvalFetcher,
    query: { enabled: activeGroupId !== undefined },
  });
  const user = userQuery.data?.data;
  const currentUsername = user?.username;
  const isAdmin = Boolean(
    membersQuery.data?.data.some((member) => member.username === currentUsername && member.role === "ADMIN"),
  );

  const tabs: Tab[] = [];
  if (activeGroupId !== undefined) {
    const base = `/groups/${activeGroupId}`;
    tabs.push(
      { label: "Tasks", href: base, active: location === base || location.startsWith(`${base}/tasks`) },
      { label: "Rewards", href: `${base}/rewards`, active: location.startsWith(`${base}/rewards`) },
      { label: "Bonus rules", href: `${base}/bonus-rules`, active: location.startsWith(`${base}/bonus-rules`) },
      { label: "Leaderboard", href: `${base}/leaderboard`, active: location.startsWith(`${base}/leaderboard`) },
      { label: "Transfers", href: `${base}/transfers`, active: location.startsWith(`${base}/transfers`) },
      { label: "Movements", href: `${base}/movements`, active: location.startsWith(`${base}/movements`) },
      { label: "Members", href: `${base}/members`, active: location.startsWith(`${base}/members`) },
    );
    if (isAdmin) {
      tabs.push(
        {
          label: "Invite members",
          href: `${base}/invitations`,
          active: location.startsWith(`${base}/invitations`),
        },
        {
          label: "Settings",
          href: `${base}/config`,
          active: location.startsWith(`${base}/config`),
        },
      );
    }
  }

  const initial = (user?.displayName || user?.username || "?").charAt(0).toUpperCase();

  return (
    <div className={styles.shell}>
      <aside className={styles.sidebar}>
        <Link href="/" className={styles.brand}>
          Matrimillas
        </Link>

        <nav className={styles.nav} aria-label="Main navigation">
          <p className={styles.sectionLabel}>General</p>
          <Link href="/" className={styles.navItem} data-active={location === "/"}>
            <Icon name="home" />
            <span className={styles.navText}>Home</span>
          </Link>
          {user?.role === "SUPERADMIN" && (
            <>
              <Link
                href="/admin/users"
                className={styles.navItem}
                data-active={location.startsWith("/admin/users")}
                aria-current={location.startsWith("/admin/users") ? "page" : undefined}
              >
                <Icon name="user" />
                <span className={styles.navText}>Usuarios</span>
              </Link>
              <Link
                href="/admin/statistics"
                className={styles.navItem}
                data-active={location.startsWith("/admin/statistics")}
                aria-current={location.startsWith("/admin/statistics") ? "page" : undefined}
              >
                <Icon name="chart" />
                <span className={styles.navText}>Estadísticas globales</span>
              </Link>
            </>
          )}

          <p className={styles.sectionLabel}>Groups</p>
          <div className={styles.groups}>
            {groups.map((group) => (
              <Link
                key={group.id}
                href={`/groups/${group.id}`}
                className={styles.navItem}
                data-active={group.id === activeGroupId}
                aria-current={group.id === activeGroupId ? "page" : undefined}
              >
                <span className={styles.groupAvatar} aria-hidden="true">
                  {group.name?.charAt(0).toUpperCase()}
                </span>
                <span className={styles.navText}>{group.name}</span>
              </Link>
            ))}
            <Link href="/groups/new" className={styles.navItem} data-active={location === "/groups/new"}>
              <Icon name="plus" />
              <span className={styles.navText}>Create group</span>
            </Link>
          </div>
        </nav>

        <div className={styles.sidebarFooter}>
          <p className={styles.sectionLabel}>Account</p>
          <Link href="/profile" className={styles.navItem} data-active={location.startsWith("/profile")}>
            <Icon name="user" />
            <span className={styles.navText}>Profile</span>
          </Link>
          <button type="button" className={styles.navItem} onClick={() => setTokenState({ state: "LOGGED_OUT" })}>
            <Icon name="logout" />
            <span className={styles.navText}>Log out</span>
          </button>
        </div>
      </aside>

      <div className={styles.main}>
        <header className={styles.topBar}>
          {tabs.length > 0 ? (
            <nav className={styles.tabs} aria-label={`Sections of ${activeGroup?.name ?? "the group"}`}>
              {activeGroup && <span className={styles.tabsTitle}>{activeGroup.name}</span>}
              {tabs.map((tab) => (
                <Link
                  key={tab.href}
                  href={tab.href}
                  className={styles.tab}
                  data-active={tab.active}
                  aria-current={tab.active ? "page" : undefined}
                >
                  {tab.label}
                </Link>
              ))}
            </nav>
          ) : (
            <span className={styles.pageLabel}>Overview</span>
          )}
          <div className={styles.topBarActions}>
            {user && (
              <span className={styles.balance} data-negative={(user.balance ?? 0) < 0} title="Your current points">
                {user.balance ?? 0} pts
              </span>
            )}
            <ThemeToggle />
            <Link href="/profile" className={styles.avatar} aria-label="Profile">
              {initial}
            </Link>
          </div>
        </header>

        <div className={styles.content}>{children}</div>
      </div>
    </div>
  );
};
