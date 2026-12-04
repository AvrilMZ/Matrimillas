# Notificación de aprobación o rechazo

## Envío del resultado

Cuando se efectúa la revisión de una entrega, cada participante de la tarea recibe un mail con el resultado:

- **Aprobación:** los puntos que recibió, su saldo actualizado en el grupo y, si la tarea es colaborativa, los puntos de cada participante.
- **Rechazo:** quién rechazó y el motivo, si lo cargó. Si la entrega todavía puede apelarse, quien la subió recibe el link para pedir una re-revisión. Si la entrega rechazada ya era una re-revisión, el mail aclara que el rechazo es definitivo.

Ambos mails incluyen la fecha de envío de la entrega en hora argentina y un link a la lista de entregas de la tarea.

El envío usa la base de notificaciones (ver *Envío de notificaciones por mail*): `TaskReviewService` publica `SubmissionApprovedEvent` o `SubmissionRejectedEvent`, y las plantillas `SubmissionApprovedNotification` y `SubmissionRejectedNotification` los escuchan.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `events/` | `SubmissionApprovedEvent.java`, `SubmissionRejectedEvent.java` | Eventos con la entrega aprobada, o con la entrega rechazada y la review que la rechazó. |
| `services/` | `TaskReviewService.java` | Publica el evento que corresponde según el estado en que queda la entrega después de la review. |
| `services/notifications/` | `SubmissionApprovedNotification.java` | Plantilla de aprobación: un mail por participante activo, con sus puntos y su saldo. |
| `services/notifications/` | `SubmissionRejectedNotification.java` | Plantilla de rechazo: un mail por participante activo, con el link de apelación o el aviso de rechazo definitivo. |

## Decisiones de diseño

### 1. El evento de aprobación se publica después de repartir los puntos

- **Contexto:** el mail necesita los puntos de cada participante y el saldo actualizado.
- **Decisión:** publicar `SubmissionApprovedEvent` después de `distributePointsIfApproved`.
- **Motivo:** la plantilla lee los valores ya calculados en lugar de recalcularlos.

### 2. El evento de rechazo incluye la review

- **Contexto:** una entrega puede tener varias reviews en caso de `ALL_REVIEWERS_APPROVED`, y el mail tiene que decir quién la rechazó y por qué.
- **Decisión:** `SubmissionRejectedEvent` lleva, además de la entrega, la review que la rechazó.
- **Motivo:** el evento se publica justo después de guardar esa review. Así la plantilla no tiene que buscar la review de rechazo entre todas las reviews.

### 3. Sin mail de aprobación en la autoaprobación

- **Contexto:** con `NO_APPROVAL_NEEDED` la entrega se aprueba al subirla, en `TaskSubmissionService`, sin revisión.
- **Decisión:** el evento de aprobación se publica solo en `TaskReviewService`.
- **Motivo:** la historia se centra en el resultado de una revisión, y en este caso, si bien se trata de una tarea "aprobada", es un comportamiento ya conocido por el usuario, quien ve los puntos acreditados automáticamente al subir la entrega.

### 4. Destinatarios: los participantes de la tarea

- **Contexto:** `TaskSubmission` solo guarda quién la subió, pero no contempla a todos los participantes de una tarea colaborativa, quienes se encuentran en `Task`.
- **Decisión:** recorrer `task.getParticipantAssignments()`, la misma lista que usa, filtrando a miembros inactivos con `GroupMember.isActive()`.
- **Motivo:** el mail llega a todos los participantes de la tarea, con el valor de cada uno.

### 5. Solo quien subió la entrega recibe el link de apelación

- **Contexto:** `TaskAppealService` solo permite apelar a quien subió la entrega.
- **Decisión:** en un rechazo apelable, el link de apelación va solo en el mail de quien la subió; a los demás participantes se les indica que quien la subió puede pedir una re-revisión.
- **Motivo:** evita enviar un link que al resto le daría un error de permisos.

### 6. Fecha de subida en hora argentina

- **Contexto:** la revisión puede llegar horas o días después de la entrega, y una persona puede tener varias entregas de la misma tarea.
- **Decisión:** mostrar la fecha de envío con `ArgentinaTime.formatDateTime(submission.getCreatedAt())`.
- **Motivo:** identifica de qué entrega se trata.

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Mi entrega fue aprobada y, cuando se alcanza la aprobación final, recibo un mail con los puntos acreditados y mi saldo actualizado | Si la entrega queda `APPROVED`, `TaskReviewService` publica `SubmissionApprovedEvent` después de `distributePointsIfApproved`. La plantilla lee `TaskParticipant.pointsAwarded` y el saldo con `PointBalanceService.getBalance(member).groupBalance()`. |
| La tarea exige la aprobación de todos los Reviewers y, cuando aprueba uno solo y faltan otros, no recibo mail de aprobación todavía | Con `ALL_REVIEWERS_APPROVED`, si faltan reviewers la entrega sigue `PENDING` y no se publica ningún evento. |
| Mi entrega fue rechazada y, cuando se confirma el rechazo, recibo un mail indicando quién la rechazó, el motivo si lo cargó y que puedo pedir una re-revisión | Si la entrega queda `REJECTED`, se publica `SubmissionRejectedEvent` con la review recién creada. La plantilla muestra el nombre del reviewer, el comentario si no está vacío y, si `canBeAppealed()`, el link a `/groups/{id}/tasks/{taskId}/submissions/{submissionId}/appeal` para quien la subió. |
| Una re-revisión fue rechazada y, cuando se confirma, el mail aclara que el rechazo es definitivo y no admite nuevas apelaciones | Una re-revisión tiene `appealOf`, por lo que `canBeAppealed()` es falso y el mail indica que la decisión es final, sin link de apelación. |
| La tarea fue colaborativa y, cuando se resuelve la revisión, todos los participantes reciben el mail con los puntos que le tocaron a cada uno | Ambas plantillas recorren `task.getParticipantAssignments()` y envían un mail a cada participante activo. En la aprobación, si hay más de un participante, el mail lista los puntos de cada uno. |
