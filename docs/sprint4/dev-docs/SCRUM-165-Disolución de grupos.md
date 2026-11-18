# Disolución de grupos

## Resumen

Un grupo pasa a `DISSOLVED` cuando queda sin integrantes activos. `GroupDissolutionService` centraliza el cierre: liquida los saldos de los miembros, desactiva las membresías, da de baja las tareas, expira las invitaciones pendientes y registra la auditoría. `dissolveGroup` disuelve directamente; `dissolveIfNoActiveMembers` sólo lo hace si el grupo no tiene miembros activos. Ambos bloquean el grupo con `findByIdForUpdate` y son idempotentes: si ya está disuelto no vuelven a actuar.

## Disparadores

- **Salida del último miembro:** `GroupLeaveServiceImpl.leaveGroup` disuelve si el grupo tiene un solo integrante activo; en los demás casos liquida la salida y luego llama a `dissolveIfNoActiveMembers`.
- **Expulsión:** `GroupKickServiceImpl.kickMember` llama a `dissolveIfNoActiveMembers` después de desactivar al expulsado.
- **Eliminación de cuenta:** `UserServiceImpl.deleteUser` disuelve el grupo si el usuario es su único integrante activo. Si es admin de un grupo con más miembros, rechaza la baja con `409` y pide transferir la administración o disolver el grupo; si no es admin, sólo abandona el grupo.
- **Grupo ya disuelto:** no se vuelve a liquidar ni a auditar.

## Efectos de la disolución

- **Saldos:** por cada integrante activo, `settleForDissolution` descuenta del saldo global los puntos positivos (`losePoints`), cancela la deuda si el saldo es negativo (`credit(-balance)`) y guarda un `GroupMemberSettlement` con motivo `GROUP_DISSOLUTION` y monto `max(balance, 0)`. También se limpian los lotes de puntos restantes.
- **Membresías:** todas las membresías activas pasan a inactivas (`member.leave()`).
- **Tareas:** se marca `Task.deletedAt` (baja lógica). Las entregas pendientes pasan a `REJECTED` porque `TaskSubmission.getStatus` lo deriva de `group.isDissolved()`; no se acreditan puntos.
- **Invitaciones:** las pendientes se expiran con `expireNow`. Consultar o aceptar una invitación de un grupo disuelto responde `409 The group is dissolved`.
- **Grupo:** se persiste `status = DISSOLVED` y `dissolvedAt`.
- **Auditoría:** se guarda una entrada `GROUP_DISSOLVED`, actor `SYSTEM`, con id y nombre del grupo.

## API y errores

- `GET /groups` excluye los grupos disueltos de la lista visible para el usuario.
- Las operaciones que pasan por `requireMember` o `requireAdmin` responden `409`; salir, expulsar, el preview de salida, el canje de recompensas y las invitaciones validan el estado explícitamente.
- `GET /admin/audit-log` (sólo `SUPERADMIN`) devuelve las entradas ordenadas por `createdAt` e `id` descendente.
- `GlobalStatisticsDTO` incorpora `dissolvedGroups`, calculado con `countByStatus(DISSOLVED)`.

## Interfaz

- `LeaveGroupDialog`: el único miembro ya puede confirmar la salida; el diálogo avisa que el grupo se disolverá y que se liquidan saldos y se cancelan deudas.
- `GroupInvitationStatus`: muestra el detalle del `409` al consultar o aceptar una invitación de un grupo disuelto.
- `GlobalStatisticsScreen`: agrega la tarjeta «Grupos disueltos» y la sección «Auditoría de disoluciones».

## Archivos principales

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/group/` | `Group.java`, `GroupStatus.java`, `GroupExitReason.java` | Estado, fecha de disolución y motivo de liquidación. |
| `services/` | `GroupDissolutionService.java` | Cierre transaccional e idempotente del grupo. |
| `services/` | `GroupLeaveServiceImpl.java`, `GroupKickServiceImpl.java`, `UserServiceImpl.java` | Disparadores de la disolución. |
| `model/task/submission/` | `TaskSubmission.java` | Rechazo derivado de las entregas pendientes. |
| `services/` | `GroupInvitationServiceImpl.java`, `GroupInvitationRepository.java` | Expiración de invitaciones y respuesta `409`. |
| `model/audit/`, `services/`, `controllers/` | `AuditLogEntry.java`, `AuditLogService.java`, `AuditLogController.java` | Registro y consulta de la auditoría. |
| `schemas/user/`, `services/` | `GlobalStatisticsDTO.java`, `GlobalStatisticsServiceImpl.java` | Contador de grupos disueltos. |
| `frontend/src/` | `LeaveGroupDialog.tsx`, `GroupInvitationStatus.tsx`, `GlobalStatisticsScreen.tsx` | Salida del último miembro, aviso de invitación y panel de auditoría. |

## Pruebas

| Caso | Evidencia |
| --- | --- |
| El último miembro que sale disuelve el grupo | `GroupLeaveServiceTest#leaveGroupDissolvesGroupWhenSoleMemberLeaves`, `GroupLeaveIntegrationTest#soleMemberLeavingDissolvesGroup` |
| El último admin que elimina su cuenta disuelve el grupo | `UserServiceTest#deleteUserWhoIsOnlyMemberAdminDissolvesGroupAndDeletesAccount` |
| Un admin con otros miembros no puede eliminar su cuenta | `UserServiceTest#deleteUserWhoAdministersAGroupWithOtherMembersIsRejected` |
| Las estadísticas informan grupos disueltos | `GlobalStatisticsServiceTest#returnsOnlyAggregatedPlatformStatistics`, `GlobalStatisticsControllerTest#superadminCanViewAggregatedStatisticsOnly` |
| El único miembro puede salir desde la interfaz | `LeaveGroupDialog.test.tsx` (`sole members can leave and dissolve the group`) |
