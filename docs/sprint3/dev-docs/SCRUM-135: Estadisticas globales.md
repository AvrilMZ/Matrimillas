# Estadísticas globales

## Consulta de estadísticas

La operación se expone mediante `GET /admin/statistics`. `GlobalStatisticsController` delega en `GlobalStatisticsService`, que obtiene cuatro valores agregados: la cantidad total de usuarios registrados, la cantidad de cuentas con estado `SUSPENDED`, la cantidad de grupos con al menos una membresía activa y la suma de los balances de todos los usuarios.

La respuesta contiene únicamente esos valores; no incluye usuarios, grupos, saldos individuales, tareas ni movimientos. El total de puntos en circulación se calcula sumando los balances actuales de los usuarios, no reconstruyendo los puntos a partir del historial de movimientos.

## Acceso desde la interfaz

La ruta `/admin/statistics` muestra la pantalla `GlobalStatisticsScreen`. El enlace «Estadísticas globales» del menú lateral solo aparece para un usuario con rol global `SUPERADMIN`. Antes de consultar las estadísticas, la pantalla obtiene el usuario autenticado y habilita la consulta únicamente si su rol es `SUPERADMIN`.

Si un usuario sin permisos abre la ruta directamente, la pantalla muestra «Acceso denegado» y no solicita las estadísticas. Si la API responde `403`, también se presenta un mensaje de permisos. Los errores al verificar la sesión o cargar los datos se muestran explícitamente en la pantalla.

La autorización no depende solamente de la interfaz: `SecurityConfig` protege las rutas `/admin/**` y `GlobalStatisticsController` exige `SUPERADMIN`. Una solicitud directa de un usuario autenticado sin ese rol recibe `403 Forbidden`, sin ejecutar el servicio de estadísticas.

## Organización de archivos

| Ubicación                               | Archivos                                                                  | Propósito                                                                                              |
| --------------------------------------- | ------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ |
| `schemas/user/`                         | `GlobalStatisticsDTO.java`                                                | Define la respuesta limitada a los cuatro indicadores agregados.                                       |
| `controllers/`                          | `GlobalStatisticsController.java`                                         | Expone `GET /admin/statistics` y requiere el rol `SUPERADMIN`.                                         |
| `services/`                             | `GlobalStatisticsService.java`                                            | Compone las consultas agregadas de usuarios, cuentas suspendidas, grupos activos y puntos.             |
| `services/repositories/`                | `UserRepository.java`, `GroupMemberRepository.java`                       | Cuenta usuarios por estado y suma balances; cuenta los grupos distintos que tienen membresías activas. |
| `config/security/`                      | `SecurityConfig.java`                                                     | Restringe las rutas `/admin/**` al rol global `SUPERADMIN`.                                            |
| `screens/`                              | `GlobalStatisticsScreen.tsx`, `GlobalStatisticsScreen.module.css`         | Verifica permisos, consulta y muestra los cuatro indicadores, además de estados de carga y error.      |
| `components/`                           | `DashboardShell.tsx`                                                      | Muestra el acceso de navegación a las estadísticas solo al superadministrador.                         |
| `Navigation.tsx`                        | `Navigation.tsx`                                                          | Registra la ruta `/admin/statistics` dentro de las pantallas autenticadas.                             |
| `api/model/statistics/`, `api/schemas/` | `get-global-statistics.ts`, `GlobalStatisticsDTO.zod.ts`                  | Consulta el endpoint y valida la respuesta en el frontend.                                             |
| `frontend/api-docs.json`                | `api-docs.json`                                                           | Documenta el endpoint administrativo y el esquema de respuesta en OpenAPI.                             |
| `backend/src/test/`                     | `GlobalStatisticsControllerTest.java`, `GlobalStatisticsServiceTest.java` | Verifica la respuesta agregada, los permisos y la composición de las métricas.                         |

## Criterios de aceptación

| Criterio                                                                      | Implementación                                                                                                                                                                                                              |
| ----------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Mostrar el total de usuarios registrados y la cantidad de cuentas suspendidas | `GlobalStatisticsService` cuenta todos los usuarios y los usuarios con estado `SUSPENDED`; `GlobalStatisticsScreen` muestra ambos valores.                                                                                  |
| Mostrar la cantidad de grupos activos                                         | `GroupMemberRepository` cuenta los grupos distintos que tienen al menos una membresía activa.                                                                                                                               |
| Mostrar el volumen de puntos en circulación                                   | `UserRepository` suma los balances de todos los usuarios; si no hay balances, la consulta devuelve cero.                                                                                                                    |
| Mostrar solo datos generales, sin saldos individuales ni tareas               | `GlobalStatisticsDTO` contiene únicamente los cuatro agregados. La API no devuelve registros de usuario, grupo, saldo o tarea.                                                                                              |
| No mostrar el acceso a estadísticas a usuarios comunes                        | `DashboardShell` renderiza el enlace solo cuando el rol del usuario es `SUPERADMIN`.                                                                                                                                        |
| Impedir la consulta a usuarios sin permisos y mostrar un mensaje adecuado     | La pantalla verifica el rol y no habilita la consulta para otros usuarios. El backend devuelve `403 Forbidden` por las reglas de seguridad y el control del controlador; la pantalla muestra un mensaje de acceso denegado. |

## API

| Método y ruta           | Autenticación                    | Comportamiento                                                                                                        | Errores                                                                                                                                                                                                                    |
| ----------------------- | -------------------------------- | --------------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `GET /admin/statistics` | Requiere JWT y rol `SUPERADMIN`. | Devuelve `totalUsers`, `suspendedUsers`, `activeGroups` y `pointsInCirculation` en un objeto JSON; responde `200 OK`. | `401 Unauthorized`: falta un JWT válido o la cuenta no está habilitada. <br/>`403 Forbidden`: el usuario autenticado no tiene rol `SUPERADMIN`; se devuelve el problema `urn:product-example:problem:missing-permissions`. |

## Decisiones de diseño

### 1. La API expone agregados y no registros de dominio

- **Contexto:** la administración necesita conocer el uso general de la plataforma, sin acceder a información privada de cada grupo o usuario.
- **Decisión:** la respuesta contiene solamente contadores y la suma global de balances; no incluye identificadores, detalles de cuentas, tareas ni saldos individuales.
- **Motivo:** separar las métricas de los listados administrativos evita exponer información que no es necesaria para este caso de uso.

### 2. El acceso se valida en el frontend y en el backend

- **Contexto:** ocultar un enlace no impide que un usuario navegue directamente a una ruta o invoque la API.
- **Decisión:** el menú y la pantalla verifican el rol antes de presentar o consultar datos, y el endpoint requiere `SUPERADMIN` mediante las reglas de seguridad y `@PreAuthorize`.
- **Motivo:** la interfaz proporciona una experiencia clara y el backend mantiene la autorización efectiva aunque se omita la interfaz.

### 3. Un grupo activo se cuenta por sus membresías activas

- **Contexto:** la entidad de grupo no tiene un estado propio; la actividad se registra en las membresías.
- **Decisión:** se considera activo un grupo que tenga al menos una membresía con `active = true`; cada grupo se cuenta una sola vez.
- **Motivo:** la consulta utiliza el estado existente del dominio y evita contar varias veces los grupos con múltiples miembros activos.
