# Suspensión y reactivación de usuarios

## Cambio de estado de una cuenta

La operación se expone mediante `PATCH /admin/users/{username}/status`. El endpoint recibe un `UserStatusUpdateDTO` con `status` igual a `SUSPENDED` o `ACTIVE`; `UserRestController` toma el username del administrador desde el principal autenticado y delega en `UserService.updateUserStatus`.

`UserServiceImpl` busca la cuenta por username y actualiza únicamente su estado: `User.suspend` establece `SUSPENDED` y `User.reactivate` establece `ACTIVE`. La operación no elimina ni modifica las membresías, puntos, tareas u otros datos asociados a la cuenta. Si el superadmin intenta suspenderse a sí mismo, el servicio rechaza la operación con `ConflictException`.

## Bloqueo de cuentas suspendidas

El inicio de sesión comprueba que la cuenta esté habilitada antes de emitir tokens. Para una cuenta suspendida, `UserServiceImpl.loginUser` responde con un error que informa: «Tu cuenta está suspendida. Contactá al administrador de la plataforma.» El refresh de sesión también descarta cuentas que no estén habilitadas.

La autenticación de cada solicitud con JWT vuelve a consultar la cuenta y exige que esté habilitada. Por eso, un token emitido antes de la suspensión deja de autenticar nuevas solicitudes protegidas, incluidas las operaciones de grupos. Al reactivar la cuenta, las solicitudes vuelven a poder autenticarse y los datos previamente conservados siguen disponibles.

## Acceso desde la interfaz

`AdminUsersScreen` presenta una acción en cada fila del listado administrativo: «Suspender» para una cuenta `ACTIVE` y «Reactivar» para una cuenta suspendida. La acción llama a `PATCH /admin/users/{username}/status`; al completarse, invalida la consulta del listado para mostrar el estado actualizado. Mientras hay una modificación en curso, las acciones quedan deshabilitadas. Si falla, la pantalla muestra el mensaje devuelto por la API.

El listado y la modificación requieren el rol global `SUPERADMIN`. El control se aplica en `SecurityConfig` para las rutas `/admin/**` y en `UserRestController`; los usuarios autenticados sin ese rol reciben `403 Forbidden`, sin ejecutar la modificación.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/user/` | `User.java`, `UserStatus.java` | Mantiene el estado persistido de la cuenta y define las operaciones para suspender y reactivar. `isEnabled` solo habilita cuentas `ACTIVE`. |
| `schemas/user/` | `UserStatusUpdateDTO.java` | Valida el estado solicitado (`ACTIVE` o `SUSPENDED`) y lo traduce al enum del modelo. |
| `controllers/` | `UserRestController.java` | Expone `PATCH /admin/users/{username}/status`, obtiene el administrador autenticado y devuelve `204 No Content` al actualizar. |
| `services/` | `UserService.java`, `UserServiceImpl.java` | Busca la cuenta, impide que el administrador suspenda su propia cuenta y cambia su estado sin modificar los datos asociados. También impide iniciar o renovar una sesión suspendida. |
| `config/security/` | `SecurityConfig.java`, `JwtAuthenticationProvider.java` | Restringe las rutas administrativas a `SUPERADMIN` y verifica que la cuenta siga habilitada al autenticar cada JWT. |
| `screens/` | `AdminUsersScreen.tsx`, `AdminUsersScreen.module.css` | Presenta el estado y la acción contextual por usuario, actualiza el listado y muestra errores de la API. |
| `api/model/users/`, `api/schemas/` | `update-user-status.ts`, `UserStatusUpdateDTO.zod.ts` | Cliente de la mutación y validación del body de actualización de estado. |
| `backend/src/test/` | `UserRestControllerTest.java`, `UserServiceTest.java` | Verifica permisos, suspensión, reactivación, rechazo de la autosuspensión y bloqueo de inicio de sesión. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Mostrar «Suspender» para una cuenta activa y «Reactivar» para una suspendida | `AdminUsersScreen` elige la acción según el estado del usuario y envía el estado objetivo a la API. |
| Suspender una cuenta activa | `PATCH /admin/users/{username}/status` con `{"status":"SUSPENDED"}` actualiza la cuenta y responde `204`. |
| Reactivar una cuenta suspendida | El mismo endpoint con `{"status":"ACTIVE"}` restablece el estado activo y responde `204`. |
| Bloquear las operaciones de grupos de una cuenta que ya tenía sesión iniciada | `JwtAuthenticationProvider` consulta el estado actual y rechaza la autenticación si la cuenta está suspendida; las rutas de grupos requieren autenticación. |
| Impedir el inicio de sesión e informar el motivo | `loginUser` no emite tokens y devuelve un error con el mensaje específico para cuentas suspendidas. |
| Conservar grupos, puntos y tareas al reactivar | La actualización cambia únicamente el campo `status` del usuario; no elimina ni modifica las entidades asociadas. |
| Impedir que el administrador suspenda su propia cuenta | `UserServiceImpl` rechaza la autosuspensión con `409 Conflict` y un mensaje adecuado. |
| Impedir que un usuario común cambie estados | `SecurityConfig` y `@PreAuthorize` requieren `SUPERADMIN`; la API responde `403 Forbidden`. |

## API

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `PATCH /admin/users/{username}/status` | Requiere JWT y rol `SUPERADMIN`. | Recibe `{"status":"SUSPENDED"}` o `{"status":"ACTIVE"}`. Actualiza el estado de la cuenta indicada y responde `204 No Content`. | `400 Bad Request`: body inválido o estado no admitido. <br/>`401 Unauthorized`: falta un JWT válido o la cuenta ya no está habilitada. <br/>`403 Forbidden`: el usuario no tiene rol `SUPERADMIN`. <br/>`404 Not Found`: no existe el username indicado. <br/>`409 Conflict`: el administrador intenta suspender su propia cuenta. |

## Decisiones de diseño

### 1. La suspensión conserva los datos de la cuenta

- **Contexto:** la suspensión es temporal y la reactivación debe permitir retomar la actividad previa.
- **Decisión:** se persiste el cambio de estado en `User`, sin borrar ni alterar grupos, puntos, tareas o membresías.
- **Motivo:** la autorización se controla a partir del estado de la cuenta; no hace falta modificar ni reconstruir los datos de dominio al reactivar.

### 2. Se valida el estado actual en cada solicitud autenticada

- **Contexto:** una cuenta puede suspenderse mientras tiene un JWT vigente.
- **Decisión:** `JwtAuthenticationProvider` vuelve a cargar la cuenta y verifica `isEnabled` al autenticar cada solicitud.
- **Motivo:** un token emitido con anterioridad no mantiene el acceso a las operaciones protegidas después de la suspensión.