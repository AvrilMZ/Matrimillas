# Reporte de ejecución — Sprint 3

**Grupo:** 01  
**Sprint:** SCRUM Sprint 3 (22/10/2026 – 04/11/2026)  
**Responsable de QA:** Bruno Branger  
**Fecha del reporte:** 04/11/2026

---

## 1. Alcance

Durante el Sprint 3 se verificaron las historias, tareas y correcciones de errores comprometidas por el equipo. La validación de QA combinó:

- ejecución de la suite automatizada de backend;
- ejecución de la suite automatizada de frontend;
- verificación manual de los flujos de interfaz;
- revisión de merge requests y de la cobertura reportada por CI;
- escritura de tests nuevos en las historias asignadas a QA.

El Sprint cerró con **17 historias finalizadas**, **1 tarea finalizada** (`SCRUM-128`) y **10 errores finalizados**. `SCRUM-109` y `SCRUM-30` se incorporaron a `dev` al cierre del sprint, por lo que sus casos de aceptación se ejecutaron y se incluyen en este reporte.

### 1.1. Historias y tareas consideradas

| Ticket    | Tipo     | Título                                                       | Prioridad | Estado     | ¿Ejecutada por QA? |
| --------- | -------- | ------------------------------------------------------------ | --------- | ---------- | ------------------ |
| SCRUM-137 | Historia | Salida voluntaria de un grupo                                | High      | Finalizado | Sí                 |
| SCRUM-135 | Historia | Estadísticas globales                                        | Low       | Finalizado | Sí                 |
| SCRUM-134 | Historia | Suspensión y reactivación de usuarios                        | Low       | Finalizado | Sí                 |
| SCRUM-132 | Historia | Catálogo de recompensas                                      | Highest   | Finalizado | Sí                 |
| SCRUM-130 | Historia | Registro de combos                                           | High      | Finalizado | Sí                 |
| SCRUM-129 | Historia | Creación de recompensas                                      | Highest   | Finalizado | Sí                 |
| SCRUM-125 | Historia | Ver usuarios de la plataforma                                | Low       | Finalizado | Sí                 |
| SCRUM-122 | Historia | Canje de puntos por recompensas                              | Highest   | Finalizado | Sí                 |
| SCRUM-104 | Historia | Historial de movimientos de puntos                           | High      | Finalizado | Sí                 |
| SCRUM-103 | Historia | Aplicación acumulativa de bonificaciones sobre entregas      | Medium    | Finalizado | Sí                 |
| SCRUM-101 | Historia | Expulsión de un integrante                                   | High      | Finalizado | Sí                 |
| SCRUM-35  | Historia | Acreditación automática de combos                            | High      | Finalizado | Sí                 |
| SCRUM-32  | Historia | Ver combos disponibles                                       | High      | Finalizado | Sí                 |
| SCRUM-22  | Historia | Ranking de puntos / Leaderboard                              | High      | Finalizado | Sí                 |
| SCRUM-19  | Historia | Visualización de actividades con valor modificado por reglas | Medium    | Finalizado | Sí                 |
| SCRUM-128 | Tarea    | Cambio de Mailpit al servicio de mails                       | High      | Finalizado | Sí                 |
| SCRUM-109 | Historia | Eliminación de categorías del grupo                          | Lowest    | Finalizado | Sí                 |
| SCRUM-30  | Historia | Favoritos                                                    | Medium    | Finalizado | Sí                 |

Los 10 errores finalizados se detallan en la sección 5.

### 1.2. Criterio de ejecución

- Un caso se marca `OK (A)` cuando su verificación principal está cubierta por un test automatizado que pasó en la corrida de cierre.
- Un caso se marca `OK (M)` cuando se verificó manualmente sobre el flujo de interfaz o contra la API.
- Un caso se marca `OK (A+M)` cuando tuvo cobertura automatizada y además verificación manual del comportamiento visible.
- Un caso se marca `OK (M, deuda)` cuando pasó la verificación manual pero no existe un test automatizado específico.

---

## 2. Resumen de ejecución

### 2.1. Suites automatizadas

| Suite     | Comando                                   |   Casos |   Pasan | Fallan | Deshabilitados | Resultado            |
| --------- | ----------------------------------------- | ------: | ------: | -----: | -------------: | -------------------- |
| Backend   | `mvn -Djacoco.haltOnFailure=false verify` |     468 |     465 |      0 |              3 | BUILD SUCCESS        |
| Frontend  | `npx vitest run`                          |      30 |      30 |      0 |              0 | 8 archivos aprobados |
| **Total** | —                                         | **498** | **495** |  **0** |          **3** | **Sin fallos**       |

La corrida de backend finalizó el **04/11/2026 a las 17:00:22 (-03:00)**. Maven analizó 192 clases y la verificación de JaCoCo terminó con `All coverage checks have been met`. La corrida de frontend se ejecutó el **04/11/2026 a las 16:59:34** y aprobó los 8 archivos de test. La cifra coincide con los **498 tests** reportados por GitLab para el commit `7ee38209`.

Los 3 casos deshabilitados son los heredados de `UserRestControllerTest` por los bugs SCRUM-90 y SCRUM-91, abiertos en el Sprint 1 y ajenos al alcance del Sprint 3:

- `updateCurrentUserReturnsNoContent` — `@Disabled("Bug SCRUM-90: PATCH /user devuelve 500")`
- `updateCurrentUserWithTakenEmailReturnsConflict` — `@Disabled("Bug SCRUM-90: PATCH /user devuelve 500")`
- `updateUserWithoutAuthenticationIsRejected` — `@Disabled("Bug SCRUM-91: PATCH /user sin autenticar responde 403 en lugar de 401")`

### 2.2. Casos documentados

| Tipo de verificación                              |   Casos |
| ------------------------------------------------- | ------: |
| Automatizados (`A`)                               |      77 |
| Automatizados y manuales (`A+M`)                  |      30 |
| Manuales (`M`)                                    |      15 |
| Manuales con deuda de automatización (`M, deuda`) |       8 |
| **Total**                                         | **130** |

En total, **107 casos tienen evidencia automatizada** y **23 son verificaciones manuales**. Los casos de `SCRUM-109` y `SCRUM-30` se agregaron al cierre con sus flujos automatizados y su validación de interfaz.

### 2.3. Verificación manual

Además de la suite automatizada se verificaron manualmente los flujos que no se ejercen de punta a punta desde los tests:

- salida voluntaria de un grupo, incluyendo transferencia de propiedad y popup de confirmación;
- expulsión de integrantes y desaparición del leaderboard;
- catálogo, creación y canje de recompensas;
- registro y visualización de combos;
- estadísticas globales y listado de usuarios de plataforma;
- suspensión y reactivación de cuentas;
- visualización de reglas de bonificación sobre tareas;
- entrega real del mail de reseteo de contraseña mediante el servicio externo;
- fecha de nacimiento en el perfil y efecto de la regla de cumpleaños;
- eliminación de categorías, preview de tareas abiertas, confirmación y reasignación a “Sin categoria”;
- favoritos, estado vacío, reutilización de una tarea y autocompletado editable del formulario;
- correcciones de los bugs arrastrados del Sprint 2.

---

## 3. Casos de prueba por historia

### 3.1. SCRUM-137 — Salida voluntaria de un grupo

**Implementación:** `GroupLeaveServiceTest`, `GroupLeaveIntegrationTest`, `GroupRestControllerTest` (`leaveGroup*`, `getLeavePreview*`) y `LeaveGroupDialog.test.tsx`.

| ID        | Caso / criterio de aceptación                           | Pasos / precondición                                                          | Resultado esperado                                                                       | Estado   | Evidencia                                                                                                                                                                             |
| --------- | ------------------------------------------------------- | ----------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-137-01 | Miembro con saldo positivo o cero se sale del grupo     | Un miembro con saldo global y grupal mayor o igual a cero confirma la salida  | La membresía queda inactiva, el usuario pierde sus puntos y ya no puede acceder al grupo | OK (A+M) | `GroupLeaveServiceTest#leaveGroupDeactivatesMemberAndSettlesGroupPoints`, `GroupLeaveIntegrationTest#memberLeavesAndDisappearsFromMembersAndLeaderboard`, `LeaveGroupDialog.test.tsx` |
| CP-137-02 | Miembro con saldo negativo no puede salir               | Un miembro con deuda global o deuda dentro del grupo intenta salir            | La salida se rechaza con un mensaje que indica que no puede tener deudas                 | OK (A+M) | `leaveGroupRejectsNegativeGlobalBalance`, `leaveGroupRejectsNegativeGroupBalance`, `global negative balance blocks leaving`, `group negative balance blocks leaving`                  |
| CP-137-03 | Owner no puede salir sin transferir la propiedad        | El owner intenta salir sin elegir un nuevo owner                              | La salida se rechaza y se muestra el error correspondiente                               | OK (A+M) | `leaveGroupRejectsAdminWithoutNewOwner`, `requires an admin to select the next owner and sends it`                                                                                    |
| CP-137-04 | Owner transfiere la propiedad y luego sale              | El owner elige un nuevo owner y confirma la salida                            | La propiedad se transfiere al miembro elegido y la salida se concreta                    | OK (A+M) | `leaveGroupTransfersAdminRoleToSelectedMember`, `adminLeavesAfterTransferringOwnership`                                                                                               |
| CP-137-05 | Único miembro del grupo no puede salir                  | El único miembro del grupo intenta salir                                      | La salida se rechaza con un mensaje informativo                                          | OK (A+M) | `leaveGroupRejectsSoleMember`, `soleMemberCannotLeave`, `sole members cannot confirm leaving`                                                                                         |
| CP-137-06 | El miembro sale y desaparece de miembros y leaderboard  | Un miembro con tareas entregadas se sale del grupo                            | Deja de aparecer en miembros y leaderboard, pero sus entregas históricas se conservan    | OK (A+M) | `GroupLeaveIntegrationTest#memberLeavesAndDisappearsFromMembersAndLeaderboard` y verificación manual de entregas históricas                                                           |
| CP-137-07 | Reingreso y nueva salida no descuentan puntos dos veces | El usuario vuelve a ser invitado, se reincorpora y se vuelve a salir          | Los puntos se liquidan una sola vez por salida efectiva                                  | OK (A)   | `GroupLeaveIntegrationTest#rejoiningAndLeavingAgainDoesNotDeductPointsTwice`                                                                                                          |
| CP-137-08 | Popup de confirmación informa qué se pierde             | El miembro selecciona la opción de salir                                      | Se muestra un popup de confirmación antes de ejecutar la salida                          | OK (M)   | Verificación manual sobre `LeaveGroupDialog`                                                                                                                                          |
| CP-137-09 | Grupo inexistente o usuario no miembro                  | Se intenta salir de un grupo inexistente o de un grupo al que no se pertenece | La operación devuelve 404 o 403 según corresponda                                        | OK (A)   | `leaveGroupRejectsUnknownGroup`, `leaveGroupRejectsNonMember`, `leaveGroupForNonMemberReturnsForbidden`                                                                               |

### 3.2. SCRUM-135 — Estadísticas globales

**Implementación:** `GlobalStatisticsServiceTest` y `GlobalStatisticsControllerTest`.

| ID        | Caso / criterio de aceptación                                     | Pasos / precondición                                                                            | Resultado esperado                                                                | Estado   | Evidencia                                                                                                                                         |
| --------- | ----------------------------------------------------------------- | ----------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-135-01 | Administrador ve total de usuarios y suspendidos                  | Un superadmin consulta las estadísticas globales                                                | Se devuelve el total de usuarios registrados y la cantidad de cuentas suspendidas | OK (A+M) | `GlobalStatisticsServiceTest#returnsOnlyAggregatedPlatformStatistics`, `GlobalStatisticsControllerTest#superadminCanViewAggregatedStatisticsOnly` |
| CP-135-02 | Administrador ve grupos activos y puntos en circulación           | Un superadmin consulta las estadísticas globales                                                | Se devuelve la cantidad de grupos activos y el volumen total de puntos            | OK (A)   | `GlobalStatisticsServiceTest#returnsOnlyAggregatedPlatformStatistics`                                                                             |
| CP-135-03 | Las estadísticas sólo exponen datos agregados                     | Un superadmin consulta las estadísticas                                                         | No se exponen saldos, tareas ni datos privados de grupos o usuarios               | OK (A)   | `GlobalStatisticsServiceTest#returnsOnlyAggregatedPlatformStatistics`                                                                             |
| CP-135-04 | Usuario común no puede ver estadísticas                           | Un usuario no administrador intenta consultar las estadísticas o busca el acceso en la interfaz | La consulta se rechaza y no existe botón o pantalla visible para ese usuario      | OK (A+M) | `GlobalStatisticsControllerTest#regularUserCannotViewStatistics`                                                                                  |
| CP-135-05 | La pantalla de estadísticas es visible sólo para el administrador | El superadmin navega a la sección de estadísticas                                               | La pantalla muestra los indicadores agregados sin detalle privado                 | OK (M)   | Verificación manual de la pantalla                                                                                                                |

### 3.3. SCRUM-134 — Suspensión y reactivación de usuarios

**Implementación:** `UserRestControllerTest`, `UserServiceTest`, `JwtAuthenticationProviderTest` y `SuperAdminBootstrapTest`.

| ID        | Caso / criterio de aceptación                                     | Pasos / precondición                                                                                         | Resultado esperado                                                                         | Estado   | Evidencia                                                                                                                                       |
| --------- | ----------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------ | -------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-134-01 | El listado muestra estado y acción disponible                     | Un superadmin abre el listado de usuarios                                                                    | Cada fila muestra el estado del usuario y el botón Suspender o Reactivar según corresponda | OK (A+M) | `UserRestControllerTest#superadminCanListPlatformUsers`, verificación manual                                                                    |
| CP-134-02 | Suspender una cuenta activa                                       | El superadmin suspende un usuario ACTIVO                                                                     | El estado del usuario pasa a SUSPENDIDO                                                    | OK (A)   | `UserRestControllerTest#superadminCanSuspendPlatformUser`, `UserServiceTest#updateUserStatusSuspendsAndReactivatesAccount`                      |
| CP-134-03 | Reactivar una cuenta suspendida                                   | El superadmin reactiva un usuario SUSPENDIDO                                                                 | El estado del usuario vuelve a ACTIVO                                                      | OK (A)   | `UserRestControllerTest#superadminCanReactivatePlatformUser`, `UserServiceTest#updateUserStatusSuspendsAndReactivatesAccount`                   |
| CP-134-04 | Suspender un usuario logueado bloquea su operatoria               | Un usuario suspendido intenta seguir operando con un token válido                                            | El token deja de dar acceso y el usuario no puede operar en los grupos                     | OK (A)   | `JwtAuthenticationProviderTest#rejectsBannedUserEvenWhenTokenIsValid`                                                                           |
| CP-134-05 | Un usuario suspendido no puede iniciar sesión                     | Un usuario SUSPENDIDO intenta iniciar sesión                                                                 | El login se rechaza y se informa el motivo de la suspensión                                | OK (A)   | `UserServiceTest#loginWithSuspendedAccountReturnsReason`                                                                                        |
| CP-134-06 | La reactivación conserva los datos previos                        | Un usuario suspendido es reactivado                                                                          | Sus grupos, puntos, tareas y demás datos se mantienen en el estado anterior                | OK (A+M) | `UserServiceTest#updateUserStatusSuspendsAndReactivatesAccount`, verificación manual                                                            |
| CP-134-07 | No se permite la auto-suspensión ni la acción de usuarios comunes | El superadmin intenta suspender su propia cuenta o un usuario común intenta cambiar el estado de otra cuenta | La operación se rechaza con un error adecuado                                              | OK (A)   | `superadminCannotSuspendOwnAccount`, `UserServiceTest#updateUserStatusRejectsSuspendingActingUser`, `regularUserCannotChangePlatformUserStatus` |

### 3.4. SCRUM-132 — Catálogo de recompensas

**Implementación:** `RewardServiceTest`, `RewardRestControllerTest` y `RewardIntegrationTest`.

| ID        | Caso / criterio de aceptación                                 | Pasos / precondición                                                               | Resultado esperado                                                      | Estado   | Evidencia                                                                                                                      |
| --------- | ------------------------------------------------------------- | ---------------------------------------------------------------------------------- | ----------------------------------------------------------------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------ |
| CP-132-01 | El miembro sólo ve recompensas de su grupo                    | Un miembro consulta el catálogo de su grupo existiendo recompensas de otros grupos | Sólo se devuelven las recompensas del grupo consultado                  | OK (A)   | `getRewardsReturnsGroupAvailableRewardsForMember`, `rewardsAreIsolatedBetweenGroupsAndDuplicatedNamesIgnoreCase`               |
| CP-132-02 | El catálogo muestra las recompensas con su costo              | Un miembro consulta un grupo con recompensas registradas                           | Se listan todas las recompensas disponibles con su costo asociado       | OK (A)   | `getRewardsReturnsGroupAvailableRewardsForMember`, `getRewardsReturnsOk`                                                       |
| CP-132-03 | Un grupo sin recompensas muestra un mensaje informativo       | Un miembro consulta el catálogo de un grupo sin recompensas                        | Se devuelve una lista vacía y la interfaz muestra el estado informativo | OK (A+M) | `getRewardsWithoutRewardsReturnsEmptyList`, `getRewardsWithoutAvailableRewardsReturnsEmptyList`, verificación manual           |
| CP-132-04 | Un usuario que no pertenece al grupo no puede ver el catálogo | Un usuario ajeno al grupo intenta consultar sus recompensas                        | La operación se rechaza y se muestra un error adecuado                  | OK (A)   | `getRewardsAsOutsiderThrowsMissingPermissions`, `getRewardsAsOutsiderReturnsForbidden`, `outsiderCannotSeeAnotherGroupRewards` |
| CP-132-05 | Grupo inexistente                                             | Se consulta el catálogo de un grupo inexistente                                    | Se devuelve 404                                                         | OK (A)   | `getRewardsFromMissingGroupThrowsNotFound`, `getRewardsForMissingGroupReturnsNotFound`                                         |

### 3.5. SCRUM-130 — Registro de combos

**Implementación:** `BonusRuleServiceTest`, `GroupBonusRuleRestControllerTest`, `ComboRuleIntegrationTest` y `BonusRuleForm.test.tsx`.

| ID        | Caso / criterio de aceptación                                        | Pasos / precondición                                                                    | Resultado esperado                                                                   | Estado        | Evidencia                                                                                                                                                                                                          |
| --------- | -------------------------------------------------------------------- | --------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------ | ------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| CP-130-01 | El Owner registra un combo con categoría, cantidad de tareas y bonus | El Owner completa los tres datos requeridos y confirma                                  | El combo se persiste y queda disponible para el grupo                                | OK (A+M)      | `createComboBonusRulePersistsAndReturnsDto`, `createComboBonusRuleReturnsCreated`, `ComboRuleIntegrationTest#persistsComboRule`, `sends the generated combo request shape`                                         |
| CP-130-02 | No se permite registrar un combo con datos faltantes                 | Se envía una solicitud sin categoría, sin cantidad, sin bonus o sin tipo                | La solicitud se rechaza con un error de validación y no se persiste nada             | OK (A)        | `createComboBonusRuleWithoutRequiredTasksReturnsValidationProblem`, `createBonusRuleWithoutActionReturnsBadRequest`, `createBonusRuleWithoutValueReturnsBadRequest`, `createBonusRuleWithoutTypeReturnsBadRequest` |
| CP-130-03 | El combo debe exigir al menos dos tareas                             | Se intenta registrar un combo con menos de dos tareas requeridas                        | La solicitud se rechaza con un error de validación                                   | OK (A)        | `createComboBonusRuleWithRequiredTasksBelowMinimumReturnsValidationProblem`                                                                                                                                        |
| CP-130-04 | La categoría debe existir y el bonus debe ser mayor a cero           | Se intenta registrar un combo con una categoría inexistente o con bonus cero o negativo | La solicitud se rechaza con un mensaje adecuado                                      | OK (M, deuda) | `createComboBonusRulePersistsAndReturnsDto` cubre el caso válido; los casos inválidos se verificaron manualmente y no tienen test específico                                                                       |
| CP-130-05 | Sólo el Owner puede registrar combos                                 | Un miembro sin rol de Owner intenta registrar un combo                                  | La operación se rechaza con 403                                                      | OK (A)        | `createBonusRuleAsNonAdminThrowsMissingPermissions`, `createBonusRuleAsNonAdminReturnsForbidden`                                                                                                                   |
| CP-130-06 | El formulario valida antes de enviar y arma el request correcto      | El usuario intenta enviar el formulario con campos inválidos y luego con datos válidos  | Los errores se muestran sólo al enviar y el request generado tiene la forma esperada | OK (A)        | `waits until submit to show validation errors`, `sends the generated combo request shape`                                                                                                                          |

### 3.6. SCRUM-129 — Creación de recompensas

**Implementación:** `RewardServiceTest`, `RewardRestControllerTest` y `RewardIntegrationTest`.

| ID        | Caso / criterio de aceptación                             | Pasos / precondición                                                         | Resultado esperado                                           | Estado | Evidencia                                                                                                                                             |
| --------- | --------------------------------------------------------- | ---------------------------------------------------------------------------- | ------------------------------------------------------------ | ------ | ----------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-129-01 | El Owner crea una recompensa con nombre y costo           | El Owner envía nombre y costo válidos                                        | La recompensa se persiste y aparece en el catálogo del grupo | OK (A) | `createRewardPersistsAndReturnsDto`, `createRewardReturnsCreated`                                                                                     |
| CP-129-02 | No se permite crear una recompensa sin nombre o sin costo | Se envía una recompensa con nombre en blanco o sin el campo costo            | La solicitud se rechaza con 400 y no se persiste             | OK (A) | `createRewardWithBlankNameReturnsBadRequest`, `createRewardWithoutCostReturnsBadRequest`                                                              |
| CP-129-03 | No se permite duplicar el nombre de una recompensa        | El Owner intenta crear una recompensa con un nombre ya existente en el grupo | La operación se rechaza como conflicto                       | OK (A) | `createRewardWithDuplicatedNameThrowsDuplicateEntityException`, `createRewardWithDuplicatedNameReturnsConflict`                                       |
| CP-129-04 | El costo debe ser mayor a cero                            | Se intenta crear una recompensa con costo cero o negativo                    | La solicitud se rechaza con un error de validación           | OK (A) | `createRewardWithZeroCostReturnsBadRequest`, `createRewardWithNegativeCostReturnsBadRequest`                                                          |
| CP-129-05 | Sólo el Owner puede crear recompensas                     | Un miembro común intenta crear una recompensa                                | La operación se rechaza con 403                              | OK (A) | `createRewardAsNonAdminThrowsMissingPermissions`, `createRewardAsNonAdminReturnsForbidden`                                                            |
| CP-129-06 | Grupo inexistente o falta de autenticación                | Se intenta crear una recompensa en un grupo inexistente o sin sesión         | Se devuelve 404 o 401 según corresponda                      | OK (A) | `createRewardForNonExistingGroupThrowsNotFound`, `createRewardForMissingGroupReturnsNotFound`, `createRewardWithoutAuthenticationReturnsUnauthorized` |

### 3.7. SCRUM-128 — Cambio de Mailpit al servicio de mails

**Implementación:** `PasswordResetMailServiceTest`, `UserServiceTest` y `UserRestControllerTest`.

| ID        | Caso / criterio de aceptación                          | Pasos / precondición                                                 | Resultado esperado                                                              | Estado | Evidencia                                                                                                                                          |
| --------- | ------------------------------------------------------ | -------------------------------------------------------------------- | ------------------------------------------------------------------------------- | ------ | -------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-128-01 | El mail de reseteo se genera con el formato correcto   | Se solicita el reseteo para un usuario existente                     | Se envía un mail con destinatario, asunto y cuerpo correctos                    | OK (A) | `PasswordResetMailServiceTest#sendResetPasswordMail_sendsProperlyFormattedMessage`, `UserServiceTest#requestPasswordReset_existingUser_sendsEmail` |
| CP-128-02 | La solicitud de reseteo responde correctamente         | Se solicita el reseteo con un mail registrado                        | El endpoint responde 200 y delega el envío al servicio de mails                 | OK (A) | `UserRestControllerTest#forgotPasswordCallsServiceAndReturnsOk`                                                                                    |
| CP-128-03 | Mail desconocido                                       | Se solicita el reseteo con un mail que no pertenece a ningún usuario | La operación se rechaza como no encontrada                                      | OK (A) | `forgotPasswordWithUnknownEmailReturnsNotFound`, `requestPasswordReset_nonExistingUser_throwsException`                                            |
| CP-128-04 | Token válido actualiza la contraseña y devuelve tokens | Se usa un token de reseteo vigente y una contraseña nueva válida     | La contraseña se actualiza y se devuelven los tokens de sesión                  | OK (A) | `resetPasswordAndLogin_validToken_updatesPasswordAndReturnsTokens`, `resetPasswordCallsServiceAndReturnsTokenDTO`                                  |
| CP-128-05 | Token inválido o usuario eliminado                     | Se usa un token inválido o el usuario ya no existe                   | La operación se rechaza y no se modifica ninguna contraseña                     | OK (A) | `resetPasswordAndLogin_invalidToken_throwsInvalidTokenException`, `resetPasswordAndLogin_userNotFoundInDb_throwsInvalidTokenException`             |
| CP-128-06 | Entrega real del mail mediante el servicio externo     | Se ejecuta el flujo de recuperación con un mail real                 | El mail llega a la casilla configurada y el enlace permite completar el reseteo | OK (M) | Verificación manual con el servicio de mails                                                                                                       |

### 3.8. SCRUM-126 — Fecha de cumpleaños en el perfil de usuario

**Implementación:** `BirthdayRuleTest` y `UserRestControllerTest`. Este ticket es un error del backlog, no una historia del Sprint 3, pero su corrección se verificó junto con la regla de cumpleaños.

| ID        | Caso / criterio de aceptación                        | Pasos / precondición                                                    | Resultado esperado                                       | Estado   | Evidencia                                                                                                                      |
| --------- | ---------------------------------------------------- | ----------------------------------------------------------------------- | -------------------------------------------------------- | -------- | ------------------------------------------------------------------------------------------------------------------------------ |
| CP-126-01 | La fecha de nacimiento es obligatoria en el registro | Se intenta registrar un usuario sin fecha de nacimiento                 | El registro se rechaza con un error de validación        | OK (A+M) | Validación de DTO y verificación manual del formulario                                                                         |
| CP-126-02 | La fecha de nacimiento se muestra en el perfil       | Un usuario con fecha cargada abre su perfil                             | La fecha de nacimiento se muestra correctamente          | OK (M)   | Verificación manual                                                                                                            |
| CP-126-03 | La regla de cumpleaños aplica el día del cumpleaños  | Se entrega una tarea el día del cumpleaños del miembro                  | La regla de cumpleaños se considera aplicable            | OK (A)   | `submissionOnBirthdayMeetsCondition`, `lastMinuteOfBirthdayMeetsCondition`, `wouldApplyToMemberOnBirthday`                     |
| CP-126-04 | La regla no aplica fuera del cumpleaños              | Se entrega una tarea otro día o inmediatamente después de la medianoche | La regla de cumpleaños no se aplica                      | OK (A)   | `submissionOnAnotherDayDoesNotMeetCondition`, `midnightAfterBirthdayDoesNotMeetCondition`, `wouldNotApplyToMemberOnAnotherDay` |
| CP-126-05 | La regla aplica a cualquier tarea                    | Se evalúa una tarea cualquiera el día del cumpleaños                    | La regla se considera aplicable sin restricción de tarea | OK (A)   | `appliesToAnyTask`                                                                                                             |
| CP-126-06 | Una fecha de nacimiento futura es inválida           | Se intenta registrar un usuario con fecha de nacimiento futura          | La solicitud se rechaza con 400                          | OK (A)   | `UserRestControllerTest#signUpWithFutureBirthDateReturnsBadRequest`                                                            |

### 3.9. SCRUM-125 — Ver usuarios de la plataforma

**Implementación:** `UserRestControllerTest` y `SuperAdminBootstrapTest`.

| ID        | Caso / criterio de aceptación                          | Pasos / precondición                                     | Resultado esperado                                                                                                 | Estado   | Evidencia                                                                                                                                                                                                                                  |
| --------- | ------------------------------------------------------ | -------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ | -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| CP-125-01 | El administrador ve todos los usuarios con sus datos   | Un superadmin consulta el listado de usuarios            | Se devuelven username, nombre, mail y estado de cada usuario                                                       | OK (A+M) | `superadminCanListPlatformUsers`, verificación manual                                                                                                                                                                                      |
| CP-125-02 | Un usuario común no puede ver el listado               | Un usuario no administrador intenta consultar el listado | La operación se rechaza con un error adecuado                                                                      | OK (A)   | `regularUserCannotListPlatformUsers`                                                                                                                                                                                                       |
| CP-125-03 | El listado no está disponible sin autenticación        | Se consulta el listado sin sesión                        | La solicitud se rechaza                                                                                            | OK (M)   | Verificación manual                                                                                                                                                                                                                        |
| CP-125-04 | El estado mostrado permite decidir la acción           | El listado incluye usuarios ACTIVO y SUSPENDIDO          | Cada fila muestra el estado correcto y la acción Suspender o Reactivar coherente                                   | OK (A+M) | `superadminCanSuspendPlatformUser`, `superadminCanReactivatePlatformUser`, verificación manual                                                                                                                                             |
| CP-125-05 | El superadmin inicial se crea o promueve correctamente | Se configura el bootstrap con credenciales válidas       | Se crea el superadmin con contraseña hasheada o se promueve la cuenta existente sólo si las credenciales coinciden | OK (A)   | `createsSuperadminWithHashedPassword`, `promotesExistingAccountOnlyWhenConfiguredCredentialsMatch`, `doesNotPromoteExistingAccountWithDifferentPassword`, `rejectsPartiallyConfiguredBootstrap`, `doesNothingWhenBootstrapIsNotConfigured` |

### 3.10. SCRUM-122 — Canje de puntos por recompensas

**Implementación:** `RewardServiceTest`, `RewardRestControllerTest` y `RewardIntegrationTest`.

| ID        | Caso / criterio de aceptación                           | Pasos / precondición                                                    | Resultado esperado                                                          | Estado | Evidencia                                                                                                                                                                         |
| --------- | ------------------------------------------------------- | ----------------------------------------------------------------------- | --------------------------------------------------------------------------- | ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-122-01 | El popup de confirmación muestra costo y saldo restante | Un miembro selecciona una recompensa para canjear                       | Se muestra el costo de la recompensa y el saldo restante antes de confirmar | OK (M) | Verificación manual                                                                                                                                                               |
| CP-122-02 | Cancelar el canje no modifica nada                      | El miembro cancela el popup de confirmación                             | No se descuenta saldo ni se registra movimiento                             | OK (M) | Verificación manual                                                                                                                                                               |
| CP-122-03 | Canje con saldo suficiente descuenta el costo           | Un miembro con saldo suficiente confirma el canje                       | El saldo se reduce en el costo de la recompensa y el canje se registra      | OK (A) | `redeemRewardDeductsUserBalance`, `memberRedeemsRewardAndSeesItInMovements`                                                                                                       |
| CP-122-04 | Canje que supera el límite de deuda es rechazado        | Un miembro sin saldo suficiente intenta canjear                         | La operación se rechaza con un mensaje informativo y no se registra nada    | OK (A) | `redeemRewardExceedingDebtLimitThrowsConflict`, `redeemRewardWhenAlreadyAtDebtLimitThrowsConflict`, `redeemWithoutEnoughPointsIsRejectedAndRecordsNothing`                        |
| CP-122-05 | Canje que llega exactamente al límite de deuda          | Un miembro con saldo justo para alcanzar el límite confirma el canje    | El canje se acepta y el saldo queda en el límite permitido                  | OK (A) | `redeemRewardReachingExactlyDebtLimitSucceeds`                                                                                                                                    |
| CP-122-06 | El movimiento registra nombre y costo de la recompensa  | Un miembro canjea una recompensa y consulta su historial                | Aparece un movimiento con el nombre de la recompensa y su costo             | OK (A) | `redeemRewardWithEnoughPointsRecordsRewardMovement`, `memberRedeemsRewardAndSeesItInMovements`                                                                                    |
| CP-122-07 | Se puede canjear la misma recompensa más de una vez     | Un miembro canjea dos veces la misma recompensa dentro del límite       | Se registran dos canjes válidos, sin bloquear el segundo                    | OK (A) | `redeemSameRewardTwiceRecordsTwoMovements`, `sameRewardCanBeRedeemedTwiceUntilDebtLimitIsReached`                                                                                 |
| CP-122-08 | Un usuario ajeno al grupo no puede canjear              | Un usuario que no pertenece al grupo intenta canjear una recompensa     | La operación se rechaza con 403                                             | OK (A) | `redeemRewardAsOutsiderThrowsMissingPermissions`, `redeemRewardAsOutsiderReturnsForbidden`, `outsiderCannotRedeemAnotherGroupReward`, `rewardCannotBeRedeemedThroughAnotherGroup` |
| CP-122-09 | Recompensa o grupo inexistente                          | Se intenta canjear una recompensa inexistente o de un grupo inexistente | La operación devuelve 404                                                   | OK (A) | `redeemMissingRewardThrowsNotFound`, `redeemRewardFromMissingGroupThrowsNotFound`, `redeemMissingRewardReturnsNotFound`                                                           |

### 3.11. SCRUM-104 — Historial de movimientos de puntos

**Implementación:** `PointMovementServiceTest` y `PointMovementRestControllerTest`.

| ID        | Caso / criterio de aceptación                               | Pasos / precondición                                                | Resultado esperado                                                      | Estado   | Evidencia                                                                                                             |
| --------- | ----------------------------------------------------------- | ------------------------------------------------------------------- | ----------------------------------------------------------------------- | -------- | --------------------------------------------------------------------------------------------------------------------- |
| CP-104-01 | Los movimientos se listan del más reciente al más antiguo   | Un miembro con varios movimientos consulta su historial             | Los movimientos aparecen ordenados por fecha descendente                | OK (A)   | `getMovementsReturnsUserMovementsOrderedByCreatedAtDesc`, `getMovementsReturnsCurrentUserMovementsOrderedRecentFirst` |
| CP-104-02 | El miembro sólo ve sus propios movimientos                  | Un miembro del grupo consulta su historial                          | No se muestran movimientos de otros miembros                            | OK (A+M) | `getMovementsReturnsCurrentUserMovementsOrderedRecentFirst`, verificación manual                                      |
| CP-104-03 | Cada movimiento muestra fecha, motivo, descripción y puntos | Un miembro consulta un historial con movimientos de distinto origen | Cada fila muestra los cuatro datos y el signo de los puntos             | OK (A+M) | DTOs de movimientos y verificación manual de la pantalla                                                              |
| CP-104-04 | Un historial sin movimientos muestra un mensaje informativo | Un miembro sin movimientos consulta su historial                    | Se devuelve una lista vacía y la interfaz muestra el estado informativo | OK (A+M) | `getMovementsReturnsEmptyWhenNoMovements`, `getMovementsReturnsEmptyListWhenNoMovements`, verificación manual         |
| CP-104-05 | Grupo inexistente                                           | Se consulta el historial de un grupo inexistente                    | Se devuelve 404                                                         | OK (A)   | `getMovementsReturns404WhenGroupMissing`                                                                              |
| CP-104-06 | Usuario no miembro                                          | Un usuario ajeno intenta consultar el historial del grupo           | Se devuelve 403                                                         | OK (A)   | `getMovementsReturns403WhenUserNotMember`                                                                             |

### 3.12. SCRUM-103 — Aplicación acumulativa de bonificaciones sobre entregas

**Implementación:** `TaskServiceTest`, `BirthdayRuleTest` y `ComboRuleIntegrationTest`.

| ID        | Caso / criterio de aceptación                                                          | Pasos / precondición                                                     | Resultado esperado                                                                             | Estado        | Evidencia                                                                                                          |
| --------- | -------------------------------------------------------------------------------------- | ------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------- | ------------- | ------------------------------------------------------------------------------------------------------------------ |
| CP-103-01 | Las reglas activas se aplican en cadena sobre el valor de la tarea                     | Una entrega aprobada cumple una o más reglas activas                     | El valor final se calcula aplicando los factores multiplicadores y sumatorios correspondientes | OK (A)        | `TaskServiceTest#appliesActiveBonusRulesWhenDistributingPoints`                                                    |
| CP-103-02 | Las reglas inactivas no se aplican                                                     | Una tarea tiene reglas inactivas asociadas                               | La distribución de puntos ignora esas reglas                                                   | OK (A)        | `TaskServiceTest#ignoresInactiveBonusRulesWhenDistributingPoints`                                                  |
| CP-103-03 | El bonus se define por la fecha de realización, no por la de aprobación                | La tarea se realiza en un día con bonus y se aprueba fuera de ese día    | El bonus se otorga de todos modos                                                              | OK (A+M)      | `BirthdayRuleTest#submissionOnBirthdayMeetsCondition`, verificación manual                                         |
| CP-103-04 | Una tarea realizada en fecha común no recibe bonus aunque se apruebe en día bonificado | La tarea se realiza en un día sin bonus y se aprueba en un día con bonus | Se otorgan los puntos originales, sin el bonus                                                 | OK (M, deuda) | Verificación manual; no hay test directo de esta combinación                                                       |
| CP-103-05 | Varias reglas y combos se acumulan correctamente                                       | Una entrega cumple más de una regla o combo en la misma operación        | El cálculo final refleja la acumulación sin duplicar bonificaciones                            | OK (M, deuda) | `ComboRuleIntegrationTest#persistsComboRule` sólo cubre persistencia; el cálculo acumulado se verificó manualmente |

### 3.13. SCRUM-101 — Expulsión de un integrante

**Implementación:** `GroupKickServiceTest`, `GroupKickIntegrationTest`, `GroupRestControllerTest` (`kickMember*`) y `KickMemberDialog.test.tsx`.

| ID        | Caso / criterio de aceptación                                                | Pasos / precondición                                                           | Resultado esperado                                                                       | Estado   | Evidencia                                                                                                                                                                               |
| --------- | ---------------------------------------------------------------------------- | ------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------- | -------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-101-01 | El Owner expulsa a un miembro                                                | El Owner selecciona un miembro y confirma la expulsión                         | El miembro pierde el acceso al grupo y sus puntos                                        | OK (A+M) | `kickMemberDeactivatesTargetAndSettlesPoints`, `adminKicksMemberAndMemberDisappearsFromMembersAndLeaderboard`                                                                           |
| CP-101-02 | La expulsión se permite aunque el miembro tenga deuda                        | El Owner expulsa a un miembro con saldo negativo                               | La expulsión se concreta y los puntos se liquidan según corresponda                      | OK (A)   | `adminKicksMemberWithNegativeDebtStillExpels`, `kickMemberSettlesZeroPointsWhenTargetHasNegativeBalance`                                                                                |
| CP-101-03 | El Owner no puede expulsarse a sí mismo                                      | El Owner intenta expulsar su propia cuenta                                     | La operación se rechaza con un mensaje informativo                                       | OK (A+M) | `kickMemberRejectsSelfKick`, `actorCannotKickThemselves`, `confirm button is disabled when no member is selected`                                                                       |
| CP-101-04 | Un miembro común no puede expulsar                                           | Un miembro sin rol de Owner intenta expulsar a otro miembro                    | La operación se rechaza con 403                                                          | OK (A)   | `kickMemberRejectsNonAdminActor`, `nonAdminCannotKickAnotherMember`, `kickMemberByNonAdminReturnsForbidden`                                                                             |
| CP-101-05 | Miembro o grupo inexistente                                                  | El Owner intenta expulsar a un miembro que no existe o de un grupo inexistente | La operación devuelve 404                                                                | OK (A)   | `kickMemberRejectsTargetNotFound`, `kickUnknownMemberReturnsNotFound`, `kickMemberRejectsUnknownGroup`                                                                                  |
| CP-101-06 | El expulsado desaparece de miembros y leaderboard pero conserva sus entregas | Un miembro con entregas es expulsado                                           | Deja de aparecer en miembros y leaderboard, pero sus entregas históricas se conservan    | OK (A+M) | `memberRowPreservedAfterKick`, `expelledMemberCannotAccessMembersEndpoint`, `adminKicksMemberAndMemberDisappearsFromMembersAndLeaderboard` y verificación manual de entregas históricas |
| CP-101-07 | Popup de confirmación con selector de miembros                               | El Owner abre el diálogo de expulsión                                          | Se muestra un selector con los miembros elegibles y se confirma el username seleccionado | OK (A+M) | `renders member select with eligible members`, `calls mutate with groupId and selected username on confirm`, `calls onClose when clicking Cancel`                                       |
| CP-101-08 | Error del backend visible en la interfaz                                     | El backend rechaza la expulsión                                                | El diálogo muestra el mensaje de error devuelto                                          | OK (A)   | `shows error message when backend returns error`                                                                                                                                        |

### 3.14. SCRUM-35 — Acreditación automática de combos

**Implementación:** no existe un test automatizado específico para la acreditación automática. La regla se apoya en `TaskServiceTest` para la distribución de puntos y en `ComboRuleIntegrationTest` para la persistencia del combo. La acreditación completa se verificó manualmente.

| ID       | Caso / criterio de aceptación                                       | Pasos / precondición                                                                     | Resultado esperado                                                     | Estado        | Evidencia                             |
| -------- | ------------------------------------------------------------------- | ---------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- | ------------- | ------------------------------------- |
| CP-35-01 | El combo no se acredita hasta que todas las tareas estén aprobadas  | Un miembro completa la cantidad de tareas requeridas y algunas siguen en revisión        | El combo permanece pendiente hasta que todas las tareas sean aprobadas | OK (M, deuda) | Verificación manual; sin test directo |
| CP-35-02 | No se acredita dos veces el mismo combo en la misma semana          | Un miembro completa otra tarea de la misma categoría después de haber recibido el combo  | El bonus no se vuelve a acreditar en la misma semana                   | OK (M, deuda) | Verificación manual; sin test directo |
| CP-35-03 | El conteo semanal se reinicia al comenzar una nueva semana          | Un miembro que completó un combo en la semana anterior realiza tareas en la nueva semana | El conteo se reinicia y el combo puede volver a acreditarse            | OK (M, deuda) | Verificación manual; sin test directo |
| CP-35-04 | Una tarea colaborativa acredita el bonus a cada participante        | Se aprueba una tarea colaborativa que completa un combo                                  | Cada participante recibe el valor total del bonus                      | OK (M, deuda) | Verificación manual; sin test directo |
| CP-35-05 | Dos combos de la misma categoría se acreditan con las mismas tareas | Existen combos de 3 y 5 tareas y el miembro completa 5 tareas de esa categoría           | Se acreditan ambos combos sin exigir 8 tareas distintas                | OK (M, deuda) | Verificación manual; sin test directo |

### 3.15. SCRUM-32 — Ver combos disponibles

**Implementación:** `BonusRuleServiceTest`, `GroupBonusRuleRestControllerTest` y `ComboRuleIntegrationTest`.

| ID       | Caso / criterio de aceptación                      | Pasos / precondición                                          | Resultado esperado                                                  | Estado | Evidencia                                                                                    |
| -------- | -------------------------------------------------- | ------------------------------------------------------------- | ------------------------------------------------------------------- | ------ | -------------------------------------------------------------------------------------------- |
| CP-32-01 | El miembro ve los combos disponibles con sus datos | Un miembro consulta los combos de un grupo con combos activos | Se muestra nombre, categoría, cantidad de tareas requeridas y bonus | OK (A) | `getBonusRulesReturnsActiveRulesForMember`, `getBonusRulesReturnsOk`                         |
| CP-32-02 | Un grupo sin combos muestra un mensaje informativo | Un miembro consulta los combos de un grupo sin combos         | La interfaz muestra el estado informativo correspondiente           | OK (M) | Verificación manual                                                                          |
| CP-32-03 | Un usuario ajeno al grupo no puede ver los combos  | Un usuario que no pertenece al grupo intenta consultarlos     | La operación se rechaza con 403                                     | OK (A) | `getBonusRulesAsOutsiderThrowsMissingPermissions`, `getBonusRulesAsOutsiderReturnsForbidden` |
| CP-32-04 | Grupo inexistente                                  | Se consultan los combos de un grupo inexistente               | Se devuelve 404                                                     | OK (A) | `getBonusRulesFromMissingGroupThrowsNotFound`, `getBonusRulesForMissingGroupReturnsNotFound` |

### 3.16. SCRUM-22 — Ranking de puntos / Leaderboard

**Implementación:** `GroupRestControllerTest` (`getLeaderboard*`), `GroupLeaveIntegrationTest` y `GroupKickIntegrationTest`.

| ID       | Caso / criterio de aceptación                           | Pasos / precondición                                        | Resultado esperado                                                   | Estado   | Evidencia                                                                                                                                                               |
| -------- | ------------------------------------------------------- | ----------------------------------------------------------- | -------------------------------------------------------------------- | -------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-22-01 | El ranking se ordena de mayor a menor puntaje           | Un miembro consulta el leaderboard de su grupo              | Los integrantes aparecen ordenados de mayor a menor según su puntaje | OK (A+M) | `getLeaderboardReturnsOk`, verificación manual del orden                                                                                                                |
| CP-22-02 | Cada fila muestra nombre, puntaje y posición            | Un miembro consulta el leaderboard                          | La lista expone los tres datos para cada integrante                  | OK (A+M) | `getLeaderboardReturnsOk`, verificación manual                                                                                                                          |
| CP-22-03 | El ranking muestra sólo el puntaje del grupo consultado | Un miembro de varios grupos consulta un grupo en particular | Se muestra únicamente su puntaje dentro de ese grupo                 | OK (A)   | `getLeaderboardUsesAuthenticatedUserAsRequester`                                                                                                                        |
| CP-22-04 | La fila del usuario actual se resalta                   | El usuario busca su posición en el ranking                  | Su fila aparece resaltada                                            | OK (M)   | Verificación manual                                                                                                                                                     |
| CP-22-05 | Dos usuarios con el mismo puntaje comparten posición    | El grupo tiene un empate de puntaje                         | Ambos integrantes reciben la misma posición                          | OK (M)   | Verificación manual                                                                                                                                                     |
| CP-22-06 | Un grupo sin integrantes devuelve un ranking vacío      | Se consulta el leaderboard de un grupo vacío                | Se devuelve una lista vacía, sin error                               | OK (A)   | `getLeaderboardCanReturnEmptyList`                                                                                                                                      |
| CP-22-07 | Grupo inexistente                                       | Se consulta el leaderboard de un grupo inexistente          | Se devuelve 404                                                      | OK (A)   | `getLeaderboardOfMissingGroupReturnsNotFound`                                                                                                                           |
| CP-22-08 | Usuario no miembro                                      | Un usuario ajeno intenta consultar el leaderboard           | Se devuelve 403                                                      | OK (A)   | `getLeaderboardForNonMemberReturnsForbidden`                                                                                                                            |
| CP-22-09 | Salida o expulsión actualiza el ranking                 | Un miembro sale o es expulsado del grupo                    | Su nombre desaparece del leaderboard y del listado de miembros       | OK (A)   | `GroupLeaveIntegrationTest#memberLeavesAndDisappearsFromMembersAndLeaderboard`, `GroupKickIntegrationTest#adminKicksMemberAndMemberDisappearsFromMembersAndLeaderboard` |

### 3.17. SCRUM-19 — Visualización de actividades con valor modificado por reglas

**Implementación:** `TaskServiceTest` (`previewsOnlyActiveBonusRulesApplicableToTheTask`) y `TaskDetails.test.tsx`.

| ID       | Caso / criterio de aceptación                             | Pasos / precondición                                                        | Resultado esperado                                                   | Estado   | Evidencia                                                            |
| -------- | --------------------------------------------------------- | --------------------------------------------------------------------------- | -------------------------------------------------------------------- | -------- | -------------------------------------------------------------------- |
| CP-19-01 | Las tareas con reglas activas se destacan en el listado   | Un miembro consulta el listado de tareas con reglas de bonificación activas | La tarea se diferencia visualmente de las que no tienen puntos extra | OK (M)   | Verificación manual                                                  |
| CP-19-02 | El detalle muestra el valor base y el valor final de hoy  | Un miembro abre el detalle de una tarea con una regla aplicable hoy         | Se muestran el valor base y el valor final potenciado                | OK (A)   | `shows the base value and the boosted value that applies today`      |
| CP-19-03 | El valor final se destaca del valor común                 | Un miembro abre el detalle de una tarea bonificada                          | El valor final aparece destacado visualmente                         | OK (M)   | Verificación manual                                                  |
| CP-19-04 | El detalle lista las reglas aplicables                    | Un miembro abre el detalle de una tarea con reglas activas                  | Se listan los nombres de las reglas que aplican                      | OK (A+M) | `explains when active rules do not apply today`, verificación manual |
| CP-19-05 | Sin reglas aplicables se muestra el valor base            | Un miembro abre una tarea sin reglas activas                                | Se muestra el valor base como valor de entrega de hoy                | OK (A)   | `shows the value if submitted today even without active bonus rules` |
| CP-19-06 | Sólo se consideran reglas activas y aplicables a la tarea | Se evalúa el preview de una tarea con reglas inactivas o no aplicables      | Esas reglas no se incluyen en el valor final                         | OK (A)   | `previewsOnlyActiveBonusRulesApplicableToTheTask`                    |

### 3.18. SCRUM-109 — Eliminación de categorías del grupo

**Implementación:** `GroupCategoryDeletionServiceTest`, `GroupCategoryControllerTest` (`getDeletionPreview*`, `deleteCategory*`), `GroupCategoryIntegrationTest` y verificación manual de `DeleteCategoryButton`/`GroupConfigScreen`.

| ID        | Caso / criterio de aceptación                                  | Pasos / precondición                                                                                    | Resultado esperado                                                                             | Estado | Evidencia                                                                                                                                                                   |
| --------- | -------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------- | ------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| CP-109-01 | El preview cuenta sólo tareas activas o pendientes de revisión | Admin consulta el preview de una categoría con tareas activas, vencidas, borradas y vencidas pendientes | El contador `openTasks` incluye sólo activas y pendientes de revisión                          | OK (A) | `previewCountsOnlyActiveAndPendingReviewTasks`                                                                                                                              |
| CP-109-02 | Categoría sin tareas devuelve preview cero                     | Admin consulta el preview de una categoría sin tareas                                                   | `openTasks` es 0                                                                               | OK (A) | `previewOfCategoryWithoutTasksIsZero`                                                                                                                                       |
| CP-109-03 | Sólo el administrador puede consultar el preview               | Un miembro no admin consulta el preview                                                                 | La operación devuelve 403 y no se ejecuta el borrado                                           | OK (A) | `previewRequiresAdmin`, `getDeletionPreviewAsNonAdminReturnsForbidden`                                                                                                      |
| CP-109-04 | Categoría sin tareas se elimina sin crear “Sin categoria”      | Admin elimina una categoría sin tareas                                                                  | La categoría desaparece, la respuesta es 204 y no se crea la categoría default                 | OK (A) | `deleteCategoryWithoutTasksRemovesIt`, `deleteCategoryReturnsNoContent`                                                                                                     |
| CP-109-05 | Categoría con tareas mueve todas a “Sin categoria”             | Admin elimina una categoría con tareas activas y borradas                                               | Las tareas quedan en “Sin categoria” y se reutiliza la categoría existente si ya estaba creada | OK (A) | `deleteCategoryMovesAllItsTasksToUncategorized`, `deleteCategoryReusesExistingUncategorized`, `GroupCategoryIntegrationTest#deletesCategoryAndMovesItsTasksToUncategorized` |
| CP-109-06 | La búsqueda de categoría ignora mayúsculas y minúsculas        | Admin borra “LIMPIEZA” cuando la categoría es “Limpieza”                                                | La categoría se elimina correctamente                                                          | OK (A) | `deleteCategoryFindsItIgnoringCase`                                                                                                                                         |
| CP-109-07 | Sólo el administrador puede eliminar                           | Un miembro no admin intenta eliminar la categoría                                                       | La operación devuelve 403 y la categoría permanece                                             | OK (A) | `deleteCategoryRequiresAdmin`, `deleteCategoryAsNonAdminReturnsForbidden`, `GroupCategoryIntegrationTest#categoryDeletionRequiresGroupAdmin`                                |
| CP-109-08 | Grupo o categoría inexistente devuelve 404                     | Admin intenta borrar una categoría de un grupo inexistente o una categoría inexistente                  | La operación falla con 404                                                                     | OK (A) | `deleteCategoryOfMissingGroupFails`, `deleteMissingCategoryFails`, `deleteMissingCategoryReturnsNotFound`                                                                   |
| CP-109-09 | Categoría usada por combo no se puede eliminar                 | Admin intenta borrar una categoría usada por una regla combo                                            | La operación devuelve 409 y no modifica las tareas                                             | OK (A) | `deleteCategoryUsedByComboRuleFails`, `deleteBlockedCategoryReturnsConflict`                                                                                                |
| CP-109-10 | “Sin categoria” no se elimina si tiene tareas                  | Admin intenta borrar “Sin categoria” con tareas; luego prueba con la categoría vacía                    | Con tareas falla con 409; vacía se elimina                                                     | OK (A) | `deleteUncategorizedWithTasksFails`, `deleteEmptyUncategorizedRemovesIt`                                                                                                    |
| CP-109-11 | Popup de confirmación al haber tareas abiertas                 | Admin pulsa eliminar en una categoría con tareas y confirma o cancela                                   | Se muestra el conteo, el aviso de reasignación y la opción de cancelar sin cambios             | OK (M) | Verificación manual de `DeleteCategoryButton` en `GroupConfigScreen`                                                                                                        |

### 3.19. SCRUM-30 — Favoritos

**Implementación:** `FavoriteServiceTest` y verificación manual de `FavoriteButton`, `FavoriteCatalog`, `TaskCreateScreen`, `TaskDetailsScreen` y `TaskItem`.

| ID       | Caso / criterio de aceptación                              | Pasos / precondición                                                    | Resultado esperado                                                                                                 | Estado   | Evidencia                                                                                                      |
| -------- | ---------------------------------------------------------- | ----------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ | -------- | -------------------------------------------------------------------------------------------------------------- |
| CP-30-01 | Marcar una tarea como favorita                             | Miembro pulsa la estrella en el listado o en el detalle                 | El favorito se guarda para el miembro y la estrella queda activa                                                   | OK (A+M) | `addFavoriteSavesTaskForMember`, verificación manual de `FavoriteButton`                                       |
| CP-30-02 | Marcar dos veces no duplica                                | Miembro vuelve a marcar una tarea que ya es favorita                    | No se crea un favorito duplicado                                                                                   | OK (A)   | `addFavoriteTwiceDoesNotDuplicate`                                                                             |
| CP-30-03 | Quitar un favorito                                         | Miembro pulsa la estrella activa                                        | El favorito se elimina y la tarea deja de aparecer en el listado                                                   | OK (A+M) | `removeFavoriteDeletesIt`, verificación manual de `FavoriteButton`                                             |
| CP-30-04 | Quitar un favorito inexistente no falla                    | Se intenta quitar un favorito que ya no existe                          | La operación termina sin error y no borra otros datos                                                              | OK (A)   | `removeNonFavoriteDoesNothing`                                                                                 |
| CP-30-05 | El listado devuelve los datos de la tarea                  | Miembro consulta sus favoritos                                          | Se devuelven id, título, categoría, método de aprobación y prioridad                                               | OK (A+M) | `getFavoritesReturnsTaskData`, verificación manual de `FavoriteCatalog`                                        |
| CP-30-06 | Sin favoritos se muestra el estado vacío                   | Miembro sin favoritos abre la sección                                   | Se muestra el mensaje “You have no favorite tasks yet…”                                                            | OK (A+M) | `getFavoritesWithoutFavoritesReturnsEmptyList`, verificación manual de `FavoriteCatalog`                       |
| CP-30-07 | Tareas borradas no aparecen en favoritos                   | Una tarea favorita se marca como borrada                                | Se omite del listado de favoritos                                                                                  | OK (A)   | `getFavoritesSkipsDeletedTasks`                                                                                |
| CP-30-08 | Tarea inexistente, borrada o de otro grupo devuelve 404    | Miembro intenta marcar una tarea inexistente, borrada o de otro grupo   | La operación falla con 404 y no guarda el favorito                                                                 | OK (A)   | `addMissingTaskFailsWithNotFound`, `addDeletedTaskFailsWithNotFound`, `addTaskOfAnotherGroupFailsWithNotFound` |
| CP-30-09 | Un usuario ajeno no puede agregar ni listar favoritos      | Un usuario que no pertenece al grupo intenta agregar o listar favoritos | La operación se rechaza por permisos                                                                               | OK (A)   | `outsiderCannotAddFavorite`, `outsiderCannotListFavorites`                                                     |
| CP-30-10 | Grupo inexistente devuelve 404                             | Miembro intenta marcar un favorito en un grupo inexistente              | La operación falla con 404                                                                                         | OK (A)   | `addFavoriteInMissingGroupFailsWithNotFound`                                                                   |
| CP-30-11 | Favoritos disponibles antes del catálogo al crear tarea    | Miembro abre la creación de tarea                                       | Se muestra “Your favorites” antes del catálogo y se puede reutilizar uno                                           | OK (M)   | Verificación manual de `TaskCreateScreen` y `FavoriteCatalog`                                                  |
| CP-30-12 | Reutilizar un favorito autocompleta un formulario editable | Miembro elige un favorito                                               | Se completan título, cupos, aprobación, prioridad, evidencia, valor y categoría; todos los campos siguen editables | OK (M)   | Verificación manual de `TaskCreateScreen#fillFromFavorite`                                                     |

---

## 4. Incorporación de SCRUM-109 y SCRUM-30 al cierre

Las dos historias que inicialmente estaban fuera del corte se mergearon a `dev` antes del cierre y se incorporaron a la verificación de QA.

| Ticket    | Título                              | Merge                             |                                                                                                    Tests backend | Verificación manual                                                   |
| --------- | ----------------------------------- | --------------------------------- | ---------------------------------------------------------------------------------------------------------------: | --------------------------------------------------------------------- |
| SCRUM-109 | Eliminación de categorías del grupo | `37b50b88` (04/11/2026 16:29 -03) | `GroupCategoryDeletionServiceTest` (13), `GroupCategoryControllerTest` (15) e `GroupCategoryIntegrationTest` (5) | Popup de confirmación y cancelación en `DeleteCategoryButton`         |
| SCRUM-30  | Favoritos                           | `7ee38209` (04/11/2026 16:49 -03) |                                                                                       `FavoriteServiceTest` (13) | Estrella, listado, estado vacío y reutilización en `TaskCreateScreen` |

Ambas historias quedaron **finalizadas** y sus casos se incluyen en las secciones 3.18 y 3.19. No quedan historias en revisión al cierre.

---

## 5. Bugs y correcciones

No se registraron bugs nuevos a partir de la ejecución de QA en este sprint. Los 10 errores del Sprint 3 ya estaban identificados al inicio o fueron levantados por el equipo durante el desarrollo, y todos quedaron finalizados.

| Ticket    | Descripción                                                                                                   | Origen                                 | Severidad | Estado     | Verificación                                                                                                                                                     |
| --------- | ------------------------------------------------------------------------------------------------------------- | -------------------------------------- | --------- | ---------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| SCRUM-121 | Al completar una tarea no se acreditaban los puntos correspondientes                                          | QA en planificación, registrado por PO | Media     | Finalizado | `TaskServiceTest#distributesActivityPointsEquallyWhenSubmissionIsApprovedAutomatically`, `#appliesActiveBonusRulesWhenDistributingPoints`                        |
| SCRUM-124 | Si el único reviewer era el admin, las tareas con aprobación debían rechazarse o impedir la autoaprobación    | QA en planificación, registrado por PO | Media     | Finalizado | `TaskServiceTest#adminOnlyReviewerCannotSubmitTaskWithApprovalNeeded`, `#allReviewersApprovalIsNotMetWhenNobodyCanReview`                                        |
| SCRUM-126 | Fecha de nacimiento obligatoria en el registro, visible en el perfil y considerada por la regla de cumpleaños | QA en planificación, registrado por PO | Media     | Finalizado | `BirthdayRuleTest`, `UserRestControllerTest#signUpWithFutureBirthDateReturnsBadRequest`                                                                          |
| SCRUM-116 | No se mostraba mensaje de error al eliminar una cuenta ingresando mal el username                             | Arrastre del Sprint 2                  | Media     | Finalizado | `UserServiceTest#deleteNonexistentUserFails` y verificación manual de la interfaz                                                                                |
| SCRUM-118 | El token de Remember Me quedaba en localStorage al recibir 403 por token inválido                             | Arrastre del Sprint 2                  | Media     | Finalizado | Verificación manual del flujo de sesión                                                                                                                          |
| SCRUM-119 | El selector de categorías del grupo debía ser un dropdown                                                     | Arrastre del Sprint 2                  | Media     | Finalizado | Verificación manual de la interfaz                                                                                                                               |
| SCRUM-120 | El reseteo de contraseña permitía usar la misma contraseña anterior                                           | Arrastre del Sprint 2                  | Media     | Finalizado | `UserRestControllerTest#resetPasswordWithCurrentPasswordReturnsBadRequest`, `UserServiceTest#resetPasswordAndLogin_currentPassword_throwsPasswordReuseException` |
| SCRUM-136 | La actualización del valor de las tareas debía ser por hora y no instantánea                                  | Equipo de desarrollo                   | Media     | Finalizado | `TaskServiceTest#rejectsValuationDuringTheLastFiveMinutesOfTheHour`, `#savesHistoricalValuationOfActiveTasksWhenVotingCloses`                                    |
| SCRUM-138 | El estado BANNED debía reemplazarse por SUSPENDED en UserStatus                                               | Equipo de desarrollo                   | Media     | Finalizado | `JwtAuthenticationProviderTest#rejectsBannedUserEvenWhenTokenIsValid`, `UserServiceTest#updateUserStatusSuspendsAndReactivatesAccount`                           |
| SCRUM-141 | Abuso de tareas sin aprobación                                                                                | Equipo de desarrollo                   | Media     | Finalizado | `TaskServiceTest#adminOnlyReviewerCannotSubmitTaskWithApprovalNeeded`, `#rejectsNoApprovalTaskCreationByNonAdmin`, `#allowsNoApprovalTaskCreationByAdmin`        |

Los cuatro bugs arrastrados del Sprint 2 incluidos en el alcance del Sprint 3 (`SCRUM-116`, `SCRUM-118`, `SCRUM-119` y `SCRUM-120`) quedaron cerrados. `SCRUM-112`, que también figuraba como pendiente en el reporte del Sprint 2, no forma parte del alcance del Sprint 3 y no se incluye en este reporte.

---

## 6. Cobertura

### 6.1. Evolución

| Momento                                                 | Cobertura   |
| ------------------------------------------------------- | ----------- |
| Al cierre del Sprint 1 (referencia)                     | 81,96 %     |
| Al cierre del Sprint 2                                  | 83,93 %     |
| Snapshot intermedio del Sprint 3 (27/10/2026, obsoleto) | 85,23 %     |
| **Al cierre del Sprint 3 (04/11/2026, post-merge)**     | **86,69 %** |

La cobertura de cierre se obtuvo de la corrida completa de `mvn verify` del 04/11/2026 a las 17:00:22. El valor reemplaza al snapshot del 27/10/2026, que había quedado desactualizado respecto de los últimos cambios del sprint.

- **Métrica:** `INSTRUCTION` de JaCoCo a nivel `BUNDLE`, la misma que evalúa el `pom.xml`.
- **Instrucciones cubiertas:** 9.298 de 10.725.
- **Umbral de CI:** 80 %.
- **Margen sobre el umbral:** +6,69 puntos porcentuales.
- **Variación contra el cierre del Sprint 2:** +2,76 puntos porcentuales.
- **Resultado del chequeo:** `All coverage checks have been met`.

### 6.2. Métricas complementarias

| Métrica       | Cobertura |
| ------------- | --------: |
| Instrucciones |   86,69 % |
| Líneas        |   88,26 % |
| Métodos       |   81,44 % |
| Ramas         |   67,71 % |

### 6.3. Cobertura por área relevante

| Paquete / área          | Instrucciones cubiertas |
| ----------------------- | ----------------------: |
| `schemas.favorite`      |                100,00 % |
| `schemas.bonus.rules`   |                100,00 % |
| `config.security`       |                 95,88 % |
| `model.group`           |                 93,71 % |
| `model.favorite`        |                 92,86 % |
| `model.groupcategory`   |                 92,00 % |
| `schemas.task`          |                 90,91 % |
| `model.bonus`           |                 90,45 % |
| `model.task`            |                 90,55 % |
| `services`              |                 88,76 % |
| `controllers`           |                 75,27 % |
| `model.task.submission` |                 68,65 % |
| `common.exception`      |                 53,10 % |
| `model.bonus.rules`     |                 52,42 % |

Las áreas con menor cobertura siguen siendo `model.bonus.rules` y `model.task.submission`. `controllers` queda en 75,27 % por la superficie nueva de favoritos y categorías. Ninguna de estas áreas bloquea el umbral porque la regla se evalúa sobre el total del bundle, pero explican parte de la deuda técnica del motor de reglas y del flujo de entregas.

### 6.4. Verificación en el pipeline

Se mantiene el job `coverage-check` con `allow_failure: false`, de modo que un merge request que baje la cobertura por debajo del 80 % no puede mergearse. La cobertura de cierre del Sprint 3 pasa a ser la nueva referencia para el Sprint 4.

---

## 7. Qué quedó sin cubrir

| Área                                             | Motivo                                                                                                         | Impacto                                                                                                           |
| ------------------------------------------------ | -------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| SCRUM-109 — Interfaz de eliminación              | No hay tests de frontend para `DeleteCategoryButton`/`GroupConfigScreen`                                       | Preview, confirmación y cancelación verificados manualmente                                                       |
| SCRUM-30 — Favoritos en backend                  | No existe `FavoriteRestControllerTest`; la cobertura es de servicio                                            | Los endpoints de favoritos no tienen test de controlador específico                                               |
| SCRUM-30 — Interfaz de favoritos                 | No hay tests de frontend para `FavoriteButton`, `FavoriteCatalog` ni `TaskCreateScreen`                        | Estrella, estado vacío y autocompletado verificados manualmente                                                   |
| SCRUM-35 — Acreditación automática de combos     | No hay test automatizado específico; se verificó manualmente                                                   | Deuda técnica: el cálculo semanal, la no duplicación y la acreditación colaborativa no están protegidos por tests |
| SCRUM-103 — Acumulación completa de reglas       | El test cubre reglas activas e inactivas, pero no todas las combinaciones de fecha de realización y aprobación | Deuda técnica: el caso “fecha común aprobada en día bonificado” se verificó sólo manualmente                      |
| Criterios de interfaz                            | Popups, estados vacíos, resaltados, botones de estado y visibilidad de estadísticas                            | Verificados manualmente; no hay tests de frontend específicos para todos esos comportamientos                     |
| SCRUM-112                                        | No figura en el alcance del Sprint 3, aunque seguía pendiente en el reporte del Sprint 2                       | Fuera del alcance de este reporte; debe confirmarse su estado con el equipo                                       |
| SCRUM-128 — Entrega real de mail                 | Depende de un servicio externo                                                                                 | El formato y el flujo se automatizaron; la entrega efectiva se verificó manualmente                               |
| Cobertura de ramas                               | 67,71 %                                                                                                        | Hay caminos alternativos sin test, principalmente en reglas de bonificación y submisiones                         |
| Tests deshabilitados de `UserRestControllerTest` | SCRUM-90 y SCRUM-91, heredados del Sprint 1                                                                    | Siguen deshabilitados y ajenos al alcance del Sprint 3                                                            |

---

## 8. Observaciones y conclusiones

1. **El Sprint 3 cierra sin fallos de ejecución.** La suite de backend ejecutó 468 casos con 0 fallos y 3 deshabilitados; la suite de frontend aprobó 30 casos en 8 archivos. La ejecución completa totalizó 498 casos sin fallos.

2. **La cobertura supera el umbral con margen.** El 86,69 % de instrucciones supera el 80 % exigido por CI y mejora en 2,76 puntos porcentuales el cierre del Sprint 2. El resultado no depende del snapshot obsoleto del 27/10/2026: se recalcula sobre la corrida de cierre post-merge.

3. **Las 17 historias finalizadas tienen verificación.** Todas cuentan con cobertura automatizada de backend, cobertura de frontend o verificación manual documentada. Las historias con mayor superficie de interfaz (`SCRUM-137`, `SCRUM-101`, `SCRUM-122`, `SCRUM-19`, `SCRUM-109`, `SCRUM-30`) combinan tests con validación manual.

4. **Los 10 errores del sprint quedaron cerrados.** Se resolvieron los cuatro bugs arrastrados del Sprint 2 y los seis errores restantes del Sprint 3. No se registraron bugs nuevos durante la ejecución de QA.

5. **Las dos historias incorporadas al cierre quedaron verificadas.** `SCRUM-109` y `SCRUM-30` se mergearon a `dev`, sumaron 34 tests backend y sus flujos de interfaz se validaron manualmente.

6. **La principal deuda es de automatización, no de calidad funcional.** La acreditación automática de combos (`SCRUM-35`) y la acumulación completa de bonificaciones (`SCRUM-103`) dependen de verificación manual. Además, favoritos no tiene test de controlador y las interfaces de favoritos y eliminación de categorías no tienen tests de frontend. Se recomienda agregar tests de integración para el cálculo semanal, la no duplicación, la acreditación colaborativa y la diferencia entre fecha de realización y fecha de aprobación.

7. **La cobertura de ramas es la métrica más floja.** El 67,71 % de ramas, junto con el 52,42 % de `model.bonus.rules`, indica que el motor de reglas es el área con más caminos alternativos sin test. Es el mejor candidato para la próxima inversión en tests.

### Recomendaciones para el Sprint 4

- Agregar `FavoriteRestControllerTest` y tests de frontend para favoritos y eliminación de categorías.
- Agregar tests de integración para `SCRUM-35` y completar los casos de `SCRUM-103`.
- Aumentar la cobertura de ramas en `model.bonus.rules` y `model.task.submission`.
- Incorporar tests de frontend para popups de confirmación, estados vacíos y resaltados del leaderboard.
- Rehabilitar los 3 tests deshabilitados cuando se corrijan SCRUM-90 y SCRUM-91.

---

## 9. Anexos

### 9.1. Suites backend relevantes para el sprint

| Suite                              | Casos | Pasan | Deshabilitados |
| ---------------------------------- | ----: | ----: | -------------: |
| `GroupLeaveServiceTest`            |    13 |    13 |              0 |
| `GroupLeaveIntegrationTest`        |     4 |     4 |              0 |
| `GroupRestControllerTest`          |    43 |    43 |              0 |
| `GlobalStatisticsServiceTest`      |     1 |     1 |              0 |
| `GlobalStatisticsControllerTest`   |     2 |     2 |              0 |
| `UserRestControllerTest`           |    23 |    20 |              3 |
| `UserServiceTest`                  |    23 |    23 |              0 |
| `JwtAuthenticationProviderTest`    |     4 |     4 |              0 |
| `SuperAdminBootstrapTest`          |     5 |     5 |              0 |
| `RewardServiceTest`                |    17 |    17 |              0 |
| `RewardRestControllerTest`         |    19 |    19 |              0 |
| `RewardIntegrationTest`            |     7 |     7 |              0 |
| `BonusRuleServiceTest`             |    15 |    15 |              0 |
| `GroupBonusRuleRestControllerTest` |    22 |    22 |              0 |
| `ComboRuleIntegrationTest`         |     1 |     1 |              0 |
| `PasswordResetMailServiceTest`     |     1 |     1 |              0 |
| `BirthdayRuleTest`                 |     7 |     7 |              0 |
| `PointMovementServiceTest`         |     4 |     4 |              0 |
| `PointMovementRestControllerTest`  |     4 |     4 |              0 |
| `TaskServiceTest`                  |    61 |    61 |              0 |
| `GroupKickServiceTest`             |     6 |     6 |              0 |
| `GroupKickIntegrationTest`         |     7 |     7 |              0 |
| `FavoriteServiceTest`              |    13 |    13 |              0 |
| `GroupCategoryDeletionServiceTest` |    13 |    13 |              0 |
| `GroupCategoryControllerTest`      |    15 |    15 |              0 |
| `GroupCategoryIntegrationTest`     |     5 |     5 |              0 |

El resto de la suite backend aporta los casos de regresión de historias anteriores y totaliza los 468 casos reportados por Maven.

### 9.2. Suites frontend ejecutadas

| Archivo                     |  Casos | Resultado |
| --------------------------- | -----: | --------- |
| `BonusRuleForm.test.tsx`    |      5 | OK        |
| `ForgotPassword.test.tsx`   |      1 | OK        |
| `KickMemberDialog.test.tsx` |      5 | OK        |
| `LeaveGroupDialog.test.tsx` |      6 | OK        |
| `Login.test.tsx`            |      1 | OK        |
| `ResetPassword.test.tsx`    |      1 | OK        |
| `TaskDetails.test.tsx`      |      7 | OK        |
| `ThemeContext.test.tsx`     |      4 | OK        |
| **Total**                   | **30** | **OK**    |

No se agregaron tests de frontend para `SCRUM-109` ni `SCRUM-30`; la suite se mantiene en 30 casos. Sus flujos de interfaz se verificaron manualmente.

### 9.3. Comandos de reproducción

```bash
cd backend
mvn -Djacoco.haltOnFailure=false verify

cd ../frontend
npx vitest run
```

### 9.4. Archivos de evidencia

- `backend/target/site/jacoco/`: reporte de cobertura de cierre post-merge del 04/11/2026.
- `backend/target/surefire-reports/`: resultados por clase de test.
- `backend/pom.xml`: configuración de JaCoCo y umbral de 0,80.
- `.gitlab-ci.yml`: jobs `test-backend` y `coverage-check`.
- `docs/sprint3/qa-docs/reporte-de-ejecucion-sprint-3.md`: este reporte.
