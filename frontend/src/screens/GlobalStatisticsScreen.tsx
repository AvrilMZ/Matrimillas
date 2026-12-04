import { useGetAuditLog, useGetGlobalStatistics, useGetUser } from "@/api/model";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GlobalStatisticsScreen.module.css";

const integerFormatter = new Intl.NumberFormat("es-AR");
const pointsFormatter = new Intl.NumberFormat("es-AR", { maximumFractionDigits: 2 });
const dateFormatter = new Intl.DateTimeFormat("es-AR", { dateStyle: "medium", timeStyle: "short" });

export const GlobalStatisticsScreen = () => {
  const currentUserQuery = useGetUser({ fetcher: orvalFetcher });
  const isSuperAdmin = currentUserQuery.data?.data.role === "SUPERADMIN";
  const statisticsQuery = useGetGlobalStatistics({
    fetcher: orvalFetcher,
    query: { enabled: isSuperAdmin },
  });
  const auditLogQuery = useGetAuditLog({
    fetcher: orvalFetcher,
    query: { enabled: isSuperAdmin },
  });

  if (currentUserQuery.isPending) {
    return <main className={styles.container}>Verificando permisos…</main>;
  }

  if (currentUserQuery.isError) {
    return (
      <main className={styles.container}>
        <p className={styles.error} role="alert">
          No se pudo verificar tu sesión. Volvé a iniciar sesión e intentá nuevamente.
        </p>
      </main>
    );
  }

  if (!isSuperAdmin) {
    return (
      <main className={styles.container}>
        <h1 className={styles.title}>Acceso denegado</h1>
        <p className={styles.description}>
          No tenés permisos para consultar las estadísticas globales de la plataforma.
        </p>
      </main>
    );
  }

  return (
    <main className={styles.container}>
      <header className={styles.header}>
        <h1 className={styles.title}>Estadísticas globales</h1>
        <p className={styles.description}>
          Información agregada sobre el uso de la plataforma. No se muestran datos privados de grupos ni usuarios.
        </p>
      </header>

      {statisticsQuery.isPending ? (
        <p className={styles.message}>Cargando estadísticas…</p>
      ) : statisticsQuery.isError ? (
        <p className={styles.error} role="alert">
          {statisticsQuery.error.status === 403
            ? "No tenés permisos para consultar las estadísticas globales de la plataforma."
            : getApiErrorMessage(statisticsQuery.error)}
        </p>
      ) : (
        <>
          <section className={styles.statistics} aria-label="Estadísticas de usuarios y grupos">
            <article className={`${styles.card} ${styles.users}`}>
              <h2 className={styles.label}>Usuarios registrados</h2>
              <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.data.totalUsers ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.suspended}`}>
              <h2 className={styles.label}>Cuentas suspendidas</h2>
              <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.data.suspendedUsers ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.groups}`}>
              <h2 className={styles.label}>Grupos activos</h2>
              <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.data.activeGroups ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.suspended}`}>
              <h2 className={styles.label}>Grupos disueltos</h2>
              <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.data.dissolvedGroups ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.points}`}>
              <h2 className={styles.label}>Puntos en circulación</h2>
              <p className={styles.value}>{pointsFormatter.format(statisticsQuery.data.data.pointsInCirculation ?? 0)}</p>
            </article>
          </section>

          <h2 className={styles.sectionTitle}>Flujo histórico de puntos</h2>
          <section className={styles.statistics} aria-label="Flujo histórico de puntos">
            <article className={`${styles.card} ${styles.positive}`}>
              <h3 className={styles.label}>Puntos ganados (positivos)</h3>
              <p className={styles.value}>+{pointsFormatter.format(statisticsQuery.data.data.positivePointsFlow ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.negative}`}>
              <h3 className={styles.label}>Puntos gastados (negativos)</h3>
              <p className={styles.value}>-{pointsFormatter.format(statisticsQuery.data.data.negativePointsFlow ?? 0)}</p>
            </article>
            <article className={`${styles.card} ${styles.net}`}>
              <h3 className={styles.label}>Flujo neto</h3>
              <p className={styles.value}>
                {(statisticsQuery.data.data.netPointsFlow ?? 0) >= 0 ? "+" : ""}
                {pointsFormatter.format(statisticsQuery.data.data.netPointsFlow ?? 0)}
              </p>
            </article>
          </section>

          <h2 className={styles.sectionTitle}>Auditoría de disoluciones</h2>
          {auditLogQuery.isPending ? (
            <p className={styles.message}>Cargando auditoría…</p>
          ) : auditLogQuery.isError ? (
            <p className={styles.error} role="alert">
              {getApiErrorMessage(auditLogQuery.error)}
            </p>
          ) : auditLogQuery.data.data.length === 0 ? (
            <p className={styles.message}>No hay grupos disueltos registrados.</p>
          ) : (
            <section className={styles.statistics} aria-label="Auditoría de disoluciones de grupos">
              {auditLogQuery.data.data.map((entry) => (
                <article key={entry.id ?? `${entry.groupId}-${entry.createdAt}`} className={styles.card}>
                  <h3 className={styles.label}>
                    {entry.groupName ?? `Grupo ${entry.groupId ?? ""}`} — {entry.groupDissolved ? "Disuelto" : "Evento"}
                  </h3>
                  <p className={styles.description}>
                    Acción: {entry.action ?? "GROUP_DISSOLVED"} · Actor: {entry.actorType ?? "SYSTEM"}
                  </p>
                  <p className={styles.description}>
                    {entry.createdAt ? dateFormatter.format(new Date(entry.createdAt)) : "Fecha no disponible"}
                  </p>
                </article>
              ))}
            </section>
          )}
        </>
      )}
    </main>
  );
};
