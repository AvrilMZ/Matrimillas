import { useGetGlobalStatistics, useGetUser } from "@/api/model";
import { GlobalStatisticsApiError } from "@/api/model/statistics";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./GlobalStatisticsScreen.module.css";

const integerFormatter = new Intl.NumberFormat("es-AR");
const pointsFormatter = new Intl.NumberFormat("es-AR", { maximumFractionDigits: 2 });

export const GlobalStatisticsScreen = () => {
  const currentUserQuery = useGetUser({ fetcher: orvalFetcher });
  const isSuperAdmin = currentUserQuery.data?.data.role === "SUPERADMIN";
  const statisticsQuery = useGetGlobalStatistics({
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
          {statisticsQuery.error instanceof GlobalStatisticsApiError && statisticsQuery.error.status === 403
            ? "No tenés permisos para consultar las estadísticas globales de la plataforma."
            : getApiErrorMessage(statisticsQuery.error)}
        </p>
      ) : (
        <section className={styles.statistics} aria-label="Estadísticas agregadas">
          <article className={`${styles.card} ${styles.users}`}>
            <h2 className={styles.label}>Usuarios registrados</h2>
            <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.totalUsers)}</p>
          </article>
          <article className={`${styles.card} ${styles.suspended}`}>
            <h2 className={styles.label}>Cuentas suspendidas</h2>
            <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.suspendedUsers)}</p>
          </article>
          <article className={`${styles.card} ${styles.groups}`}>
            <h2 className={styles.label}>Grupos activos</h2>
            <p className={styles.value}>{integerFormatter.format(statisticsQuery.data.activeGroups)}</p>
          </article>
          <article className={`${styles.card} ${styles.points}`}>
            <h2 className={styles.label}>Puntos en circulación</h2>
            <p className={styles.value}>{pointsFormatter.format(statisticsQuery.data.pointsInCirculation)}</p>
          </article>
        </section>
      )}
    </main>
  );
};
