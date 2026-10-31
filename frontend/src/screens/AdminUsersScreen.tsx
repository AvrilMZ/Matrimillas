import { useGetAdminUsers, useGetUser } from "@/api/model";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./AdminUsersScreen.module.css";

export const AdminUsersScreen = () => {
  const currentUserQuery = useGetUser({ fetcher: orvalFetcher });
  const isSuperAdmin = currentUserQuery.data?.data.role === "SUPERADMIN";
  const usersQuery = useGetAdminUsers({
    fetcher: orvalFetcher,
    query: { enabled: isSuperAdmin },
  });

  if (currentUserQuery.isPending) {
    return <main className={styles.container}>Cargando permisos…</main>;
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
        <p className={styles.description}>No tenés permisos para consultar el listado de usuarios de la plataforma.</p>
      </main>
    );
  }

  return (
    <main className={styles.container}>
      <header className={styles.header}>
        <h1 className={styles.title}>Usuarios de la plataforma</h1>
        <p className={styles.description}>Listado de cuentas registradas y su estado.</p>
      </header>

      {usersQuery.isPending ? (
        <p className={styles.empty}>Cargando usuarios…</p>
      ) : usersQuery.isError ? (
        <p className={styles.error} role="alert">
          {usersQuery.error.status === 403
            ? "No tenés permisos para consultar el listado de usuarios."
            : "No se pudo cargar el listado de usuarios. Intentá nuevamente."}
        </p>
      ) : usersQuery.data.data.length === 0 ? (
        <p className={styles.empty}>Todavía no hay usuarios registrados.</p>
      ) : (
        <div className={styles.tableWrapper}>
          <table className={styles.table}>
            <thead>
              <tr>
                <th scope="col">Username</th>
                <th scope="col">Nombre</th>
                <th scope="col">Mail</th>
                <th scope="col">Estado</th>
              </tr>
            </thead>
            <tbody>
              {usersQuery.data.data.map((user, index) => (
                <tr key={user.username ?? index}>
                  <td data-label="Username">{user.username ?? "—"}</td>
                  <td data-label="Nombre">{user.displayName ?? "—"}</td>
                  <td data-label="Mail">{user.email ?? "—"}</td>
                  <td data-label="Estado">
                    <span className={styles.status} data-status={user.status}>
                      {user.status === "BANNED" ? "Baneado" : "Activo"}
                    </span>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </main>
  );
};
