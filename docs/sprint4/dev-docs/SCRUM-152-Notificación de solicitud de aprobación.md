# Notificación de solicitud de aprobación

## Envío de la solicitud

Cuando un integrante sube la evidencia de una tarea que requiere revisión, o pide una re-revisión después de un rechazo, cada reviewer habilitado para aprobarla recibe un mail. El mail indica la tarea, quién la realizó, los puntos en juego y un link a la lista de entregas de la tarea. Si es una re-revisión, lo aclara y muestra la fecha de la entrega anterior en hora argentina.

El envío usa la base de notificaciones (ver *Envío de notificaciones por mail*): `TaskSubmissionService` y `TaskAppealService` publican `SubmissionReviewRequestedEvent`, y `SubmissionReviewRequestedNotification` lo escucha y arma un mail por destinatario.

## Destinatarios

Los destinatarios son los de `TaskSubmission.getEligibleReviewers()`, el mismo método que usa `TaskReviewService` para filtrar a los reviewers habilitados para revisar una entrega:

- Integrantes activos del grupo con rol `ADMIN` (Owner) o `REVIEWER`.
- Se excluye a todos los participantes de la tarea, incluido quien subió la entrega.
- En una re-revisión se excluye a quienes rechazaron la entrega original y, si no queda ningún otro reviewer, se los vuelve a incluir.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `events/` | `SubmissionReviewRequestedEvent.java` | Evento con la entrega que necesita revisión. |
| `services/` | `TaskSubmissionService.java` | Publica el evento al subir una entrega, solo si queda `PENDING`. |
| `services/` | `TaskAppealService.java` | Publica el evento al pedir una re-revisión. |
| `services/notifications/` | `SubmissionReviewRequestedNotification.java` | Plantilla: elige los destinatarios y arma el mail. |

## Decisiones de diseño

### 1. Se publica solo si la entrega queda pendiente

- **Contexto:** `submitTaskWithUser` se ejecuta para todas las entregas, incluidas las de tareas con autoaprobación, que no necesitan revisión.
- **Decisión:** publicar el evento solo si `submission.getStatus() == PENDING`.
- **Motivo:** una entrega con autoaprobación queda `APPROVED` apenas se sube, y las demás quedan `PENDING`. Por eso, si la entrega quedó `PENDING`, significa que alguien tiene que revisarla; es entonces cuando se debe informar a los reviewers.

### 2. La re-revisión publica el mismo evento

- **Contexto:** una re-revisión crea una entrega nueva que apunta a la rechazada con `appealOf`.
- **Decisión:** `TaskAppealService` publica `SubmissionReviewRequestedEvent`; la plantilla detecta que se trata de una re-revisión con `getAppealOf() != null`.
- **Motivo:** una re-revisión siempre queda pendiente, y la exclusión de quienes rechazaron ya la resuelve `getEligibleReviewers()`. Para saber si tiene que aclarar que es una re-revisión, a la plantilla le alcanza con mirar `getAppealOf()` de la misma entrega, así que no hace falta un evento aparte.

### 3. Destinatarios con `getEligibleReviewers()`

- **Contexto:** se debe notificar a quienes pueden aprobar la entrega.
- **Decisión:** reutilizar el método existente en lugar de calcular la lista en la plantilla.
- **Motivo:** el mail llega exactamente a quienes `TaskReviewService` va a permitir revisar.

### 4. Fecha solo en la re-revisión

- **Contexto:** en una solicitud común, la fecha de la entrega coincide con la hora de envío del mail.
- **Decisión:** mostrar una fecha solo en las re-revisiones: la de la entrega anterior, en hora argentina.
- **Motivo:** es el único caso en que la fecha aporta un dato que el reviewer no tiene.

### 5. Link a la lista de entregas

- **Contexto:** el front no tiene una pantalla para una sola entrega.
- **Decisión:** el link apunta a `/groups/{id}/tasks/{taskId}/submissions`, donde está la entrega pendiente y el formulario de revisión.
- **Motivo:** es la pantalla existente más directa a la entrega a revisar, aunque puedan verse otras entregas de la misma tarea.

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Un integrante envía la evidencia de una tarea que requiere revisión y, cuando queda pendiente, se envía un mail a cada Reviewer u Owner habilitado para aprobarla, excluyendo a quien la subió | `TaskSubmissionService.submitTaskWithUser` publica `SubmissionReviewRequestedEvent` si la entrega queda `PENDING`. La plantilla envía un mail a cada integrante de `getEligibleReviewers()`, que excluye a quien la subió. |
| La tarea está configurada como autoaprobación y, al enviar la evidencia, no se envía ninguna solicitud | Con `NO_APPROVAL_NEEDED` la entrega queda `APPROVED` al subirla, por lo que no se publica el evento. |
| Se pidió una re-revisión tras un rechazo y, cuando queda pendiente, solo se notifica a los revisores elegibles (no al que rechazó la primera vez) | `TaskAppealService.submitAppeal` publica el evento con la nueva entrega. Como tiene `appealOf`, `getEligibleReviewers()` excluye a quienes rechazaron la original. |
| Al abrir el mail veo la tarea, quién la realizó, los puntos en juego y un link a la entrega | El cuerpo incluye el título de la tarea, el nombre de quien la subió, `task.getValuation()` y el link a `/groups/{id}/tasks/{taskId}/submissions`. |
