# Ver usuarios de la plataforma

## Listado de usuarios

El listado se consulta en `GET /admin/users`. `UserRestController` delega la operación en `UserService.findAllUsersForAdmin`, que recupera todos los usuarios ordenados por username y los transforma a `AdminUserDTO`. La respuesta incluye únicamente username, nombre visible (`displayName`), mail (`email`) y estado (`ACTIVE` o `SUSPENDED`); no expone credenciales.

El único rol global de administración es `SUPERADMIN`, requerido para consultar el listado de usuarios. `ADMIN` sigue existiendo como rol de membresía de un grupo, pero no es un rol global de cuenta. La autorización se aplica tanto en las reglas HTTP de `SecurityConfig` como en el método del controlador.

## Acceso desde la interfaz

La ruta `/admin/users` muestra la pantalla `AdminUsersScreen`. El enlace «Usuarios» del menú lateral solo aparece para un `SUPERADMIN`. La pantalla también verifica el rol antes de consultar el endpoint: para otros usuarios muestra «Acceso denegado» y no solicita la lista. Si el servidor devuelve `403`, la interfaz presenta un mensaje de permisos; los estados `ACTIVE` y `SUSPENDED` se muestran como «Activo» y «Suspendido».

## Alta del superadmin

`SuperAdminBootstrap` permite crear el administrador de plataforma al iniciar la aplicación, configurando `SUPERADMIN_USERNAME`, `SUPERADMIN_EMAIL` y `SUPERADMIN_PASSWORD`. Las tres variables deben configurarse juntas; si no se configura ninguna, no se crea una cuenta. Para elevar una cuenta común mediante la configuración, deben coincidir el username, el email y la contraseña; la contraseña se almacena codificada. El registro público siempre asigna el rol `USER`, por lo que no se puede obtener un rol administrativo mediante el alta común.

## Organización de archivos

| Ubicación                          | Archivos                                                      | Propósito                                                                                                                   |
| ---------------------------------- | ------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| `model/user/`                      | `User.java`, `UserRole.java`, `UserStatus.java`               | Define los roles globales `SUPERADMIN`/`USER` y estados de cuenta; una cuenta está habilitada cuando su estado es `ACTIVE`. |
| `schemas/user/`                    | `AdminUserDTO.java`                                           | Contrato de salida del listado, limitado a username, nombre, mail y estado.                                                 |
| `controllers/`                     | `UserRestController.java`                                     | Expone `GET /admin/users` y restringe el método a `SUPERADMIN`.                                                             |
| `services/`                        | `UserService.java`, `UserServiceImpl.java`                    | Declara y ejecuta la consulta administrativa, ordenada por username.                                                        |
| `services/repositories/`           | `UserRepository.java`                                         | Provee la consulta de usuarios persistidos.                                                                                 |
| `config/security/`                 | `SecurityConfig.java`, `SuperAdminBootstrap.java`             | Restringe el listado al `SUPERADMIN` e inicializa la cuenta superadmin si se configura.                                     |
| `screens/`                         | `AdminUsersScreen.tsx`, `AdminUsersScreen.module.css`         | Consulta y presenta el listado, los estados y los mensajes de acceso/carga.                                                 |
| `components/`                      | `DashboardShell.tsx`                                          | Muestra el acceso de navegación solo al superadmin.                                                                         |
| `api/model/users/`, `api/schemas/` | `get-admin-users.ts`, `AdminUserDTO.zod.ts`                   | Cliente y esquema del endpoint generado para el listado administrativo.                                                     |
| `backend/src/test/`                | `UserRestControllerTest.java`, `SuperAdminBootstrapTest.java` | Verifica permisos, respuesta del listado y configuración inicial del superadmin.                                            |

## Criterios de aceptación

| Criterio                                                                                                  | Implementación                                                                                                                                                                                                                       |
| --------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| El administrador de plataforma ve username, nombre, mail y estado de todas las cuentas                    | `GET /admin/users` devuelve un `AdminUserDTO` por usuario. El test de controlador verifica campos y los estados `ACTIVE` y `SUSPENDED`; la interfaz traduce los estados a «Activo» y «Suspendido».                                         |
| Un usuario que no es administrador no puede ver ni consultar el listado                                   | El endpoint requiere rol `SUPERADMIN` en `SecurityConfig` y en `UserRestController`. La interfaz oculta el enlace, verifica el rol antes de consultar y muestra «Acceso denegado» al abrir la ruta directamente.                     |
| Si un usuario sin permisos intenta consultar el listado, el sistema lo impide y muestra un error adecuado | El backend responde `403 Forbidden` con el problema `missing-permissions`; el frontend muestra un mensaje de permisos. `UserRestControllerTest` verifica el `403` y que no se invoque el servicio del listado para un usuario común. |

## API

| Método y ruta      | Autenticación                    | Comportamiento                                                                                                                                                      | Errores                                                                                                                                                                                     |
| ------------------ | -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `GET /admin/users` | Requiere JWT y rol `SUPERADMIN`. | Devuelve todos los usuarios, ordenados por username. Cada elemento contiene `username`, `displayName`, `email` y `status` (`ACTIVE` o `SUSPENDED`). Responde `200 OK`. | `401 Unauthorized`: falta un JWT válido. <br/>`403 Forbidden`: el usuario autenticado no tiene rol `SUPERADMIN`; se devuelve el problema `urn:product-example:problem:missing-permissions`. |

## Decisiones de diseño

### 1. La administración global se concentra en `SUPERADMIN`

- **Contexto:** el listado de todos los usuarios requiere un permiso global explícito, distinto de los roles asignados dentro de grupos.
- **Decisión:** `SUPERADMIN` es el rol global autorizado a consultar el listado; `GroupRole.ADMIN` continúa como rol separado de membresía.
- **Alternativas consideradas:**
  - **Mantener `ADMIN` global además de `SUPERADMIN`:** conservaría dos roles con permisos globales solapados y requeriría mantener ambas autorizaciones.
- **Motivo de la decisión:** unificar los permisos globales simplifica el modelo de roles y evita confundir la administración de plataforma con `ADMIN` de grupos.

### 2. La respuesta administrativa es un DTO acotado

- **Contexto:** la entidad de usuario contiene información que no hace falta mostrar en el listado.
- **Decisión:** construir `AdminUserDTO` con username, nombre visible, mail y estado, sin devolver la entidad ni sus credenciales.
- **Alternativas consideradas:**
  - **Devolver `User` o `UserDTO`:** acoplaría la respuesta a la entidad o incluiría datos no requeridos por esta pantalla.
- **Motivo de la decisión:** el contrato expone solo los datos requeridos para gestionar y distinguir las cuentas.
