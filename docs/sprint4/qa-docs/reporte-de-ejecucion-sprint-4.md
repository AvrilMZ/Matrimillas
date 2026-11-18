# Reporte de ejecución — Sprint 4

**Grupo:** 01
**Sprint:** SCRUM Sprint 4 (06/11/2026 – 18/11/2026)
**Responsable de QA:** Martín Kupa
**Fecha del reporte:** 18/11/2026

---

## 1. Alcance

Se verificaron los **27 ítems finalizados** del sprint (12 historias, 3 tareas y 12 bugs, 202 SP). La validación combinó la suite automatizada de backend, la suite de frontend, verificación manual de los flujos de interfaz y el control de cobertura del pipeline.

**Historias:** SCRUM-123, 127, 140, 151, 152, 153, 154, 157, 158, 161, 162, 165.
**Tareas:** SCRUM-67, 139, 164.
**Bugs:** SCRUM-142, 143, 144, 145, 146, 147, 148, 149, 155, 156, 166, 167.

Los criterios de aceptación de los ítems del Sprint 4 se tomaron del export de Jira. SCRUM-67, 123, 127, 139 y 140 no figuran en ese export: se incluyen al final porque estaban comprometidos en el Acta de Planning y cerrados en el sprint. También se actualizó el catálogo acumulativo `docs/casos-de-prueba-qa.md` con los casos de SCRUM-153 y del soft delete de usuario.

**Criterio de estado:** `A` = cubierto por test automatizado que pasó en la corrida de cierre; `M` = verificado manualmente sobre la interfaz.

---

## 2. Resumen de ejecución

| Suite     | Comando                                   | Casos | Pasan | Fallan | Deshabilitados | Resultado            |
| --------- | ----------------------------------------- | ----: | ----: | -----: | -------------: | -------------------- |
| Backend   | `mvn -Djacoco.haltOnFailure=false verify` |   628 |   625 |      0 |              3 | BUILD SUCCESS        |
| Frontend  | `npx vitest run`                          |    57 |    57 |      0 |              0 | 13 archivos aprobados |
| **Total** | —                                         | **685** | **682** | **0** | **3** | **Sin fallos**       |

Los 3 casos deshabilitados siguen siendo los heredados de `UserRestControllerTest` por SCRUM-90 y SCRUM-91: `updateCurrentUserReturnsNoContent`, `updateCurrentUserWithTakenEmailReturnsConflict` y `updateUserWithoutAuthenticationIsRejected`.

| Verificación                    | Casos |
| ------------------------------- | ----: |
| Automatizada (`A`)              |    72 |
| Manual (`M`)                    |     6 |
| **Total documentado**           | **78** |

**Verificación manual:** corrección visual y de comportamiento de SCRUM-142, 144, 145, 147, 148 y 149; flujo de disolución al salir o eliminar la cuenta del último integrante (SCRUM-165).

---

## 3. Casos de prueba por historia

### 3.1. SCRUM-151 — Envío de notificaciones por mail

**Implementación:** `NotificationMailServiceTest` y las plantillas de `services/notifications/`.

| ID        | Caso / criterio de aceptación                                        | Evidencia                                                                                                 | Estado |
| --------- | -------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- | ------ |
| CP-151-01 | El asunto indica grupo y evento y el cuerpo incluye el link           | `requestShowsTaskSubmitterPointsAndLink`, `sendsOneMailPerParticipantWithTheirPointsBalanceDateAndLink` | OK (A) |
| CP-151-02 | Un usuario suspendido o eliminado no recibe mails                     | `doesNotSendMailToSuspendedUser`, `doesNotSendMailToDeletedUser`                                          | OK (A) |
| CP-151-03 | Las fechas de los mails se muestran en hora argentina                 | `sendsOneMailPerParticipantWithTheirPointsBalanceDateAndLink`, `reReviewRequestIsNotSentToTheReviewerWhoRejectedAndShowsThePreviousDate` | OK (A) |
| CP-151-04 | Un fallo de envío no interrumpe la operación que originó el aviso     | `doesNotThrowWhenMailFails`                                                                               | OK (A) |

### 3.2. SCRUM-152 — Notificación de solicitud de aprobación

**Implementación:** `SubmissionReviewRequestedNotificationTest` y `TaskServiceTest`.

| ID        | Caso / criterio de aceptación                                                              | Evidencia                                                                                    | Estado |
| --------- | ------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------- | ------ |
| CP-152-01 | Se notifica a cada Reviewer u Owner habilitado, excluyendo a quien subió y a miembros comunes | `sendsRequestToEachReviewerButNotToTheSubmitterNorToCommonMembers`                            | OK (A) |
| CP-152-02 | Una tarea con autoaprobación no genera solicitud de revisión                                | `distributesActivityPointsEquallyWhenSubmissionIsApprovedAutomatically` (no publica el evento) | OK (A) |
| CP-152-03 | En una re-revisión no se notifica al que rechazó y se muestra la fecha anterior             | `reReviewRequestIsNotSentToTheReviewerWhoRejectedAndShowsThePreviousDate`                     | OK (A) |
| CP-152-04 | El mail muestra tarea, autor, puntos en juego y link a las entregas                         | `requestShowsTaskSubmitterPointsAndLink`                                                       | OK (A) |

### 3.3. SCRUM-153 — Alerta de saldo negativo

**Implementación:** `DebtAlertLevelTest`, `DebtAlertServiceTest`, `DebtThresholdNotificationTest` y `DebtAlertIntegrationTest`.

| ID        | Caso / criterio de aceptación                                                          | Evidencia                                                                                                                                          | Estado |
| --------- | -------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-153-01 | Una deuda en el 80 % del límite envía un mail con saldo y límite                        | `debtExactlyAtWarningRatioIsWarning`, `publishesWarningEventWithBalanceLimitAndDebt`, `sendsWarningWithBalanceLimitAndDebtWhenEnteringWarningLevel`, `warnsAtEightyPercentSuppressesRepeatedWarningsAndExplainsBlockAtTheLimit` | OK (A) |
| CP-153-02 | Una deuda menor al 80 % no genera aviso                                                 | `debtBelowWarningRatioHasNoAlert`, `publishesNoneEventWhenBalanceIsPositive`                                                                        | OK (A) |
| CP-153-03 | Seguir sobre el umbral no repite la alerta                                              | `doesNotSendAnotherMailWhileRemainingInWarningLevel` e integración                                                                                  | OK (A) |
| CP-153-04 | Al llegar exactamente al límite el aviso aclara que no se pueden hacer nuevos canjes    | `debtExactlyAtTheLimitIsLimitReached`, `sendsSpecificNoticeWhenEscalatingToLimitReached` e integración                                              | OK (A) |
| CP-153-05 | Bajar del umbral reinicia la deduplicación y permite un nuevo aviso                     | `resetsStateWhenDebtFallsBelowThresholdAndWarnsAgainLater`, `downgradesStateWhenDebtFallsBackToWarningAllowsNewLimitNotice`                         | OK (A) |

### 3.4. SCRUM-154 — Configurar la vigencia de los puntos del grupo

**Implementación:** `PointsValidityPolicyTest`, `GroupServiceTest`, `GroupRestControllerTest`, `PointMovementServiceTest` y `PointsValiditySettings.test.tsx`.

| ID        | Caso / criterio de aceptación                                                  | Evidencia                                                                                                                                          | Estado |
| --------- | ------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-154-01 | El Owner configura los días y se aplican a los puntos ganados desde ese momento | `adminCanChangePointsValidity`, `updatePointsValidityReturnsNoContent`, `recordMovementUsesTheGroupPointsValidityWhenConfigured`                    | OK (A) |
| CP-154-02 | Sin vigencia propia se aplica la vigencia por defecto de la aplicación         | `returnsTheDefaultValidityWhenTheGroupHasNone`, `newGroupHasNoPointsValidity`                                                                       | OK (A) |
| CP-154-03 | Se rechazan 0, valores negativos y valores no válidos                           | `groupRejectsNonPositivePointsValidity`, `updatePointsValidityWithZeroReturnsBadRequest`, `updatePointsValidityWithNegativeValueReturnsBadRequest` | OK (A) |
| CP-154-04 | Sólo el Owner puede cambiar la vigencia                                        | `memberCannotChangePointsValidity`, `updatePointsValidityWithoutPermissionReturnsForbidden`                                                        | OK (A) |
| CP-154-05 | Cambiar la vigencia no altera el vencimiento de los puntos ya acreditados       | `changingTheGroupPointsValidityKeepsTheExpirationOfCreditedPoints`, `changingTheGroupPointsValidityDoesNotAlterAlreadyRecordedMovements`            | OK (A) |
| CP-154-06 | La interfaz muestra, guarda, elimina (valor por defecto) y reporta errores       | `PointsValiditySettings.test.tsx`                                                                                                                  | OK (A) |

### 3.5. SCRUM-157 — Vencimiento automático de puntos

**Implementación:** `PointMovementServiceTest`, `PointBalanceServiceTest`, `PointBalanceRestControllerTest` y `PointMovements.test.tsx`.

| ID        | Caso / criterio de aceptación                                                     | Evidencia                                                                                                                                  | Estado |
| --------- | --------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-157-01 | Los puntos acreditados guardan fecha de obtención y de vencimiento                 | `recordMovementUsesTheGroupPointsValidityWhenConfigured`, `pointsCreditedOnApprovalExpireAfterTheGroupPointsValidity`                      | OK (A) |
| CP-157-02 | Canjes y transferencias consumen primero los puntos que vencen antes              | `recordMovementConsumesLotsThatExpireFirst`                                                                                                | OK (A) |
| CP-157-03 | Los puntos vencidos se descuentan y se registran como “Vencimiento”               | `expirePointsDeductsBalanceAndRecordsExpirationMovement`, `expirePointsOnlyDeductsThePartThatStillBacksAPositiveBalance`                    | OK (A) |
| CP-157-04 | El vencimiento se ejecuta automáticamente sobre las membresías activas            | `expirePointsForAllMembersProcessesEveryActiveMembership`                                                                                  | OK (A) |
| CP-157-05 | El saldo informa puntos próximos a vencer, próxima fecha y detalle por fecha      | `getBalanceReturnsUpcomingExpirationsAndSoonPoints`, `getBalanceReturnsUpcomingExpirations`, `getUpcomingExpirationsGroupsPointsByExpirationDate` | OK (A) |
| CP-157-06 | La interfaz muestra el saldo, los vencimientos y el estado sin vencimientos       | `PointMovements.test.tsx`                                                                                                                  | OK (A) |

### 3.6. SCRUM-158 — Aviso de puntos próximos a vencer

**Implementación:** `PointExpirationNoticeTest` y `PointExpirationNoticeMailServiceTest`.

| ID        | Caso / criterio de aceptación                                                     | Evidencia                                                                       | Estado |
| --------- | --------------------------------------------------------------------------------- | -------------------------------------------------------------------------------- | ------ |
| CP-158-01 | El proceso diario envía un mail con cantidad, fecha de vencimiento y grupo        | `sendsNoticeForExpiringPoints`, `sendsNoticeWithAmountDateAndGroup`               | OK (A) |
| CP-158-02 | El aviso enviado queda marcado en el lote y no se envía sin lotes pendientes      | `sendsNoticeForExpiringPoints` (marca `expirationNoticeSentAt`), `doesNotSendWhenNoPendingLots` | OK (A) |

### 3.7. SCRUM-161 — Resumen mensual de cuenta por grupo

**Implementación:** `MonthlyAccountSummaryMailServiceTest`.

| ID        | Caso / criterio de aceptación                                                                    | Evidencia                                  | Estado |
| --------- | ------------------------------------------------------------------------------------------------ | ------------------------------------------- | ------ |
| CP-161-01 | El mail muestra período, saldo inicial, créditos, débitos por origen y saldo final                | `sendsSummaryWithPeriodBalancesAndBreakdown` | OK (A) |

### 3.8. SCRUM-162 — Elegir ninguno, uno o varios tipos de evidencia

**Implementación:** `TaskServiceTest` y `TaskRestControllerTest`.

| ID        | Caso / criterio de aceptación                                                               | Evidencia                                                                                                     | Estado |
| --------- | ------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------- | ------ |
| CP-162-01 | Una tarea sin tipos de evidencia acepta entregas sin adjuntos                               | `submitTaskWithoutEvidenceTypeReturnsCreated`                                                                  | OK (A) |
| CP-162-02 | Con evidencia obligatoria se rechaza la entrega sin archivo y se guarda la evidencia válida | `submitTaskWithMissingEvidenceReturnsBadRequest`, `submissionStoresUploadedEvidenceFile`                       | OK (A) |
| CP-162-03 | Una extensión no permitida se rechaza y no se persiste la entrega                           | `submissionRejectsEvidenceFileWithInvalidExtension`                                                            | OK (A) |
| CP-162-04 | Una apelación conserva la evidencia original y permite agregar archivos nuevos              | `appealWithOnlyCommentKeepsOriginalEvidence`, `appealWithNewFileStoresItInTheAppealFolder`                     | OK (A) |
| CP-162-05 | El endpoint de entregas acepta multipart con archivo y responde 201                        | `submitTaskWithMultipartFileReturnsCreated`                                                                    | OK (A) |

### 3.9. SCRUM-164 — Cambio a zona horaria argentina

**Implementación:** `ArgentinaTime`, `TaskDueDateTest`, `BirthdayRuleTest`, `DateRuleTest`, `WeekendRuleTest`, `ComboRuleTest` y `TaskServiceTest`.

| ID        | Caso / criterio de aceptación                                                       | Evidencia                                                                                                                                                | Estado |
| --------- | ----------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-164-01 | El vencimiento es una fecha local sin hora y se persiste al final del día argentino | `TaskDueDateTest#storesAFutureDueDate`, `BirthdayRuleTest#usesArgentineDateInsteadOfUtcDate`                                                             | OK (A) |
| CP-164-02 | Las reglas por rango de fechas usan la fecha argentina en ambos extremos             | `usesArgentineDateAtRangeStart`, `usesArgentineDateAtRangeEnd`, `submissionOnRangeStartMeetsCondition`, `submissionOnRangeEndMeetsCondition`             | OK (A) |
| CP-164-03 | La regla de fin de semana usa el fin de semana y la medianoche argentina             | `sundayNightInArgentinaMeetsCondition`, `mondayAfterMidnightInArgentinaDoesNotMeetCondition`, `previewUsesArgentineWeekend`                               | OK (A) |
| CP-164-04 | La semana de los combos empieza el lunes a la medianoche argentina                   | `weekStartsAtMondayMidnightInArgentina`, `comboBonusUsesTheSubmissionWeekWhenApprovalIsDelayed`                                                          | OK (A) |
| CP-164-05 | La regla de cumpleaños respeta el corte de medianoche argentina                      | `submissionBeforeMidnightInArgentinaMeetsCondition`, `midnightAfterBirthdayInArgentinaDoesNotMeetCondition`                                               | OK (A) |

### 3.10. SCRUM-165 — Disolución de grupos

**Implementación:** `GroupLeaveServiceTest`, `GroupLeaveIntegrationTest` y `UserServiceTest`.

| ID        | Caso / criterio de aceptación                                            | Evidencia                                                                                     | Estado |
| --------- | ------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------------- | ------ |
| CP-165-01 | El último miembro que sale del grupo lo disuelve                         | `leaveGroupDissolvesGroupWhenSoleMemberLeaves`, `soleMemberLeavingDissolvesGroup`             | OK (A) |
| CP-165-02 | El último admin que elimina su cuenta disuelve el grupo                  | `deleteUserWhoIsOnlyMemberAdminDissolvesGroupAndDeletesAccount`                               | OK (A) |
| CP-165-03 | Un admin con otros miembros no puede eliminar su cuenta sin resolverlo   | `deleteUserWhoAdministersAGroupWithOtherMembersIsRejected`, `deleteCurrentUserWhoAdministersAGroupReturnsConflict` | OK (A) |

### 3.11. Bugs con cobertura automatizada

**Implementación:** `TaskServiceTest`, `InputFields.test.tsx`, `GlobalStatisticsServiceTest`, `GlobalStatisticsControllerTest`, `MemberPicker.test.tsx` y `TaskDetails.test.tsx`.

| ID        | Bug / criterio de aceptación                                                | Evidencia                                                                                                                                          | Estado |
| --------- | --------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-167-01 | Un reviewer participante no puede aprobar su propia entrega colaborativa    | `reviewerWhoParticipatesCannotReviewTheSubmission`, `reviewerWhoParticipatesInTheTaskDoesNotGetTheRequest`                                          | OK (A) |
| CP-166-01 | Los campos numéricos no aceptan signos ni valores inválidos y usan paso 1  | `allows digits and uses integer steps when min is non-negative`                                                                                     | OK (A) |
| CP-166-02 | Los campos sin mínimo siguen permitiendo valores negativos                  | `allows typing a minus sign when min is not set`                                                                                                    | OK (A) |
| CP-156-01 | Se separan los flujos positivos, negativos y netos de puntos                | `GlobalStatisticsServiceTest#returnsOnlyAggregatedPlatformStatistics`, `superadminCanViewAggregatedStatisticsOnly`                                  | OK (A) |
| CP-156-02 | Las estadísticas informan los grupos disueltos                              | `superadminCanViewAggregatedStatisticsOnly`                                                                                                         | OK (A) |
| CP-155-01 | El bonus de cumpleaños se define por la fecha de envío y no por la de aprobación | `birthdayBonusUsesSubmissionDateWhenApprovedOnAnotherDay`, `birthdayBonusDoesNotUseApprovalDateWhenSubmissionWasOnAnotherDay`                    | OK (A) |
| CP-155-02 | El bonus de fin de semana se define por la fecha de envío                    | `weekendBonusUsesSubmissionDateWhenApprovedOnAWeekday`, `weekendBonusDoesNotUseApprovalDateWhenSubmissionWasOnAWeekday`                            | OK (A) |
| CP-155-03 | El bonus por rango de fechas se define por la fecha de envío                 | `dateRangeBonusUsesSubmissionDateWhenApprovedAfterTheRange`, `dateRangeBonusDoesNotUseApprovalDateWhenSubmissionWasOutsideTheRange`                | OK (A) |
| CP-155-04 | El combo usa la semana de la entrega aunque la aprobación llegue después      | `comboBonusUsesTheSubmissionWeekWhenApprovalIsDelayed`, `comboBonusIsCreditedWhenAllRequiredTasksAreApprovedInTheWeek`                             | OK (A) |
| CP-155-05 | Una apelación conserva la fecha de la entrega original para el bonus         | `birthdayBonusOfAnAppealKeepsTheOriginalSubmissionDate`, `weekendBonusOfAnAppealDoesNotUseTheAppealDate`                                            | OK (A) |
| CP-146-01 | El backend acepta y almacena un vencimiento futuro                           | `TaskDueDateTest#storesAFutureDueDate`                                                                                                              | OK (A) |
| CP-146-02 | El backend rechaza un vencimiento en el pasado                               | `TaskDueDateTest#rejectsDueDateInThePast`                                                                                                           | OK (A) |
| CP-143-01 | El desplegable muestra y filtra miembros por username y nombre visible       | `MemberPicker.test.tsx` (`shows each member…`, `filters by username…`)                                                                              | OK (A) |
| CP-143-02 | La selección con tilde se ordena primero y se puede limpiar                  | `selects and deselects members with a click`, `lists selected members first and clears the selection`                                               | OK (A) |
| CP-143-03 | El encabezado informa cuántos miembros se pueden asignar                     | `respects the maximum and shows how many people can still be assigned`                                                                              | OK (A) |
| CP-143-04 | El desplegable se cierra con Escape y con clic afuera                        | `closes with Escape and with a click outside`                                                                                                       | OK (A) |
| CP-143-05 | En el detalle sólo se ofrecen miembros que aún no participan                 | `the assign picker only offers members that are not participants yet`, `shows participant display names returned by the tasks endpoint`             | OK (A) |

### 3.12. Bugs de interfaz verificados manualmente

| ID        | Bug                                                        | Verificación                                                              | Estado |
| --------- | ---------------------------------------------------------- | ------------------------------------------------------------------------- | ------ |
| CP-142-01 | El label del formulario debe ser “Maximum submissions”      | Revisión del formulario de creación de tarea                              | OK (M) |
| CP-144-01 | El navbar del grupo no debe desbordar con muchas pestañas  | Colapso en menú hamburguesa sobre un grupo con todas las secciones        | OK (M) |
| CP-145-01 | El formulario debe informar los campos faltantes al enviar | Envío sin “Due Date” y verificación del mensaje                           | OK (M) |
| CP-147-01 | El placeholder de tareas debe respetar el dark mode        | Carga de la lista de tareas con tema oscuro                               | OK (M) |
| CP-148-01 | Los errores de formulario no deben cambiar el ancho         | Creación de reward y de bonus rule con errores visibles                   | OK (M) |
| CP-149-01 | Crear un grupo debe actualizar el sidebar                   | Alta de grupo y verificación del listado lateral                          | OK (M) |

---

## 4. Ítems del sprint sin criterios en el export de Jira

### 4.1. SCRUM-123 — Penalización por rechazos reiterados

**Implementación:** `GroupMemberConsecutiveRejectionsTest` y `TaskSubmissionApprovalsTest`.

| ID        | Caso / criterio de aceptación                                                     | Evidencia                                                                                                              | Estado |
| --------- | --------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-123-01 | Tres rechazos consecutivos dentro de 5 días marcan al integrante “bajo revisión”  | `countsThreeConsecutiveRejectionsWithinFiveDays`, `ignoresDeliveriesOlderThanFiveDays`, `breaksTheRunWhenADeliveryIsApproved` | OK (A) |
| CP-123-02 | Una aprobación intermedia corta la racha de rechazos                              | `doesNotCountARejectionRevertedByAnApprovedReReview`, `countsOnlyTheLastOutcomeOfAReReviewChain`                        | OK (A) |
| CP-123-03 | Bajo revisión se exigen dos aprobaciones distintas (o una si sólo hay un reviewer) | `underReviewNeedsTwoDistinctApprovers`, `underReviewWithOnlyOneEligibleReviewerNeedsOneApproval`                        | OK (A) |
| CP-123-04 | Dos aprobaciones consecutivas sacan al integrante del estado de revisión           | `countsApprovedDeliveriesSinceUnderReview`, `reportsOneMissingApprovalWhenOnlyOneDeliveryWasApproved`, `aRejectionBreaksTheApprovalRunSinceUnderReview` | OK (A) |

### 4.2. SCRUM-127 — Notificación de aprobación o rechazo

**Implementación:** `SubmissionApprovedNotificationTest`, `SubmissionRejectedNotificationTest` y `TaskServiceTest`.

| ID        | Caso / criterio de aceptación                                                             | Evidencia                                                                                              | Estado |
| --------- | ----------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | ------ |
| CP-127-01 | La aprobación notifica a cada participante con sus puntos, saldo y fecha                  | `sendsOneMailPerParticipantWithTheirPointsBalanceDateAndLink`                                          | OK (A) |
| CP-127-02 | El rechazo informa reviewer y motivo, y sólo el autor recibe el link de apelación         | `onlyTheSubmitterGetsTheAppealLinkWhenTheRejectionCanBeAppealed`, `doesNotShowTheReasonWhenTheReviewerLeftItBlank` | OK (A) |
| CP-127-03 | El rechazo de una re-revisión es definitivo y no incluye link de apelación                | `rejectionOfAReReviewIsFinalAndHasNoAppealLink`                                                        | OK (A) |

### 4.3. SCRUM-140 — Soft delete de usuario

**Implementación:** `UserServiceTest`, `UserRestControllerTest`, `UserIntegrationTest` y `ProfileScreen.test.tsx`.

| ID        | Caso / criterio de aceptación                                                           | Evidencia                                                                                                                    | Estado |
| --------- | --------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------- | ------ |
| CP-140-01 | La cuenta queda `DELETED`, con username y email anonimizados y la fila conservada       | `deleteUserMarksTheAccountAsDeletedAndAnonymizesItsCredentials`, `deletedUserIsAnonymizedAndCanRegisterAgainWithTheSameUsernameAndEmail` | OK (A) |
| CP-140-02 | Se eliminan los refresh tokens de la cuenta                                             | `deleteUserDropsItsRefreshTokens`                                                                                             | OK (A) |
| CP-140-03 | Un admin con otros miembros no puede eliminar la cuenta                                 | `deleteUserWhoAdministersAGroupWithOtherMembersIsRejected`, `deleteCurrentUserWhoAdministersAGroupReturnsConflict`             | OK (A) |
| CP-140-04 | Las membresías no administradoras se desactivan y conservan el historial                | `deleteUserDeactivatesTheirNonAdminGroupMemberships`                                                                           | OK (A) |
| CP-140-05 | La interfaz confirma la baja, limpia caché, cierra sesión y muestra el conflicto        | `ProfileScreen.test.tsx`                                                                                                      | OK (A) |

### 4.4. Refactors sin cambio de contrato

| ID        | Ítem                                        | Verificación                                                                 | Estado |
| --------- | ------------------------------------------- | ---------------------------------------------------------------------------- | ------ |
| CP-139-01 | SCRUM-139 — Refactor de `TaskServiceImpl`    | Suite de regresión `TaskServiceTest` (80) y `TaskRestControllerTest` (24)    | OK (A) |
| CP-67-01  | SCRUM-67 — Servicios backend a interfaz      | Suite backend completa (628 casos) sin cambios de contrato                    | OK (A) |

---

## 5. Cobertura

| Momento                              | Cobertura |
| ------------------------------------ | --------- |
| Cierre del Sprint 1 (referencia)     | 81,96 %   |
| Cierre del Sprint 2                  | 83,93 %   |
| Cierre del Sprint 3                  | 86,69 %   |
| **Cierre del Sprint 4**              | **88,25 %** |

- Métrica: `INSTRUCTION` de JaCoCo a nivel `BUNDLE`.
- Instrucciones cubiertas: **12.496 de 14.159**.
- Umbral de CI: **80 %**; margen: **+8,25 pp**.
- Variación contra el Sprint 3: **+1,56 pp**.

| Métrica       | Cobertura |
| ------------- | --------: |
| Instrucciones |   88,25 % |
| Líneas        |   89,07 % |
| Métodos       |   85,10 % |
| Ramas         |   73,03 % |

| Área                          | Cobertura |
| ----------------------------- | --------: |
| `services.notifications`      |  100,00 % |
| `model.movement`              |  100,00 % |
| `common.time`                 |  100,00 % |
| `model.group`                 |   96,30 % |
| `model.bonus.rules`           |   92,26 % |
| `services`                    |   87,13 % |
| `controllers`                 |   76,37 % |
| `schemas.audit`               |    0,00 % |

El job `coverage-check` sigue con `allow_failure: false`, por lo que un MR que baje la cobertura del 80 % no puede mergearse.

---

## 6. Qué quedó sin cubrir

| Área                                  | Situación                                                                     |
| ------------------------------------- | ----------------------------------------------------------------------------- |
| SCRUM-165 — Disolución de grupos      | Las reglas de disolución automática por inactividad, el estado 409 sobre grupos disueltos y el registro de auditoría no tienen test automatizado. |
| SCRUM-161 — Resumen mensual           | Sólo está cubierto el formato del mail; el cálculo de totales y el envío programado no tienen test. |
| SCRUM-157/158 — Vencimientos          | La vigencia de puntos recibidos por transferencia y la exclusión de avisos por puntos consumidos no tienen test directo. |
| SCRUM-142/144/145/147/148/149         | Correcciones visuales y de formulario verificadas sólo manualmente.            |
| `schemas.audit`                       | Sin cobertura; la funcionalidad de auditoría no se ejercita desde tests.       |

---

## 7. Observaciones y conclusiones

1. **El sprint cierra sin fallos.** Backend: 628 casos ejecutados, 0 fallos y 3 deshabilitados heredados; frontend: 57 casos en 13 archivos, todos aprobados. Total: 685 casos.
2. **La cobertura sube a 88,25 %.** Supera el umbral del 80 % con 8,25 pp de margen y mejora 1,56 pp el cierre del Sprint 3. Las notificaciones, los movimientos y la zona horaria quedaron al 100 % de instrucciones.
3. **Las 27 actividades del sprint tienen verificación.** Los flujos con más superficie de interfaz (notificaciones, vencimientos, múltiples evidencias, disolución y asignación de miembros) combinan tests de backend, tests de frontend y verificación manual.
4. **Los 12 bugs quedaron cerrados.** Seis tienen cobertura automatizada (143, 146, 155, 156, 166, 167) y seis se validaron manualmente (142, 144, 145, 147, 148, 149).
5. **Los 5 ítems sin criterios en el export de Jira quedaron verificados.** SCRUM-67 y 139 se validaron por regresión; 123, 127 y 140 tienen tests específicos.
6. **Desvío a revisar en SCRUM-154.** El criterio original indicaba que, sin vigencia configurada, los puntos no vencían; la implementación aplica la vigencia por defecto de 30 días (`app.points.validity`). El comportamiento está probado, pero conviene confirmar con PO si el criterio debe actualizarse.

### Comandos de reproducción

```bash
cd backend
mvn -Djacoco.haltOnFailure=false verify

cd ../frontend
npx vitest run
```

**Evidencia:** `backend/target/site/jacoco/`, `backend/target/surefire-reports/`, `backend/pom.xml` (umbral 0,80) y `.gitlab-ci.yml` (jobs `test-backend` y `coverage-check`).
