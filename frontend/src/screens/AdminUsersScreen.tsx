import { useGetAllUsers, useGetUser, useUpdateUserStatus } from "@/api/model";
import { useQueryClient } from "@tanstack/react-query";
import { getApiErrorMessage } from "@/config/api-error";
import { orvalFetcher } from "@/orval-fetcher";

import styles from "./AdminUsersScreen.module.css";

export const AdminUsersScreen = () => {
  const queryClient = useQueryClient();
  const currentUserQuery = useGetUser({ fetcher: orvalFetcher });
  const isSuperAdmin = currentUserQuery.data?.data.role === "SUPERADMIN";
  const usersQuery = useGetAllUsers({
    fetcher: orvalFetcher,
    query: { enabled: isSuperAdmin },
  });
  const updateStatusMutation = useUpdateUserStatus({
    fetcher: orvalFetcher,
    mutation: {
      onSuccess: () => queryClient.invalidateQueries({ queryKey: usersQuery.queryKey }),
    },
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
                <th scope="col">Acción</th>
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
                      {user.status === "ACTIVE" ? "Activo" : "Suspendido"}
                    </span>
                  </td>
                  <td data-label="Acción">
                    <button
                      className={styles.action}
                      type="button"
                      disabled={updateStatusMutation.isPending}
                      onClick={() =>
                        user.username &&
                        updateStatusMutation.mutate({
                          username: user.username,
                          data: { status: user.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE" },
                        })
                      }
                    >
                      {user.status === "ACTIVE" ? "Suspender" : "Reactivar"}
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {updateStatusMutation.isError && (
        <p className={styles.error} role="alert">
          {getApiErrorMessage(updateStatusMutation.error)}
        </p>
      )}
    </main>
  );
};
