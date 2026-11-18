
### Evaluación del umbral de deuda
Se calcula la deuda del integrante a partir del saldo del grupo (`PointBalanceService.getBalance(member).groupBalance()`) y se la compara con `Group.debtLimit`. El umbral de aviso es el 80 % de ese límite y se configura en `app.debt.alert-threshold` (variable `DEBT_ALERT_THRESHOLD`, por defecto `0.8`). `DebtAlertLevel.from` resuelve tres niveles: `NONE` por debajo del 80 %, `WARNING` desde el 80 % y `LIMIT_REACHED` al llegar o superar el límite. Un grupo sin límite configurado (`debtLimit <= 0`) o con saldo positivo no genera aviso.

### Aviso por correo electrónico
Luego de cada operación que modifica el saldo, `DebtAlertService` publica un `DebtThresholdEvaluatedEvent` con el integrante, el saldo resultante, el límite, la deuda y el nivel resuelto. El listener `DebtThresholdNotification` reutiliza el pipeline de correos de SCRUM-152 (`NotificationMailService`) y envía un mail con el saldo actual y el límite del grupo. Cuando el nivel es `LIMIT_REACHED`, el cuerpo aclara que no se pueden hacer nuevos canjes hasta reducir la deuda.

### Deduplicación por nivel
`GroupMember` persiste `lastDebtAlertLevel` y `lastDebtAlertSentAt`. Sólo se envía un correo cuando el nivel actual es más severo que el último nivel notificado; por eso, permanecer en `WARNING` después de la primera alerta no genera duplicados. Al bajar de deuda por debajo del 80 % el estado vuelve a `NONE` y se limpia la fecha, de modo que una futura suba vuelve a avisar. La escalada de `WARNING` a `LIMIT_REACHED` envía un segundo correo, porque es un aviso distinto y exigido por el tercer criterio de aceptación. Si el envío falla, no se marca el aviso como enviado y se reintenta en la próxima operación.

### Operaciones que disparan la evaluación
Se evalúa después de canjear un reward (`RewardServiceImpl`), después de cada transferencia tanto para el emisor como para el receptor (`TransferServiceImpl`) y al acreditar puntos de tareas aprobadas (`TaskPointsService`). Esta última evaluación permite además resetear el estado cuando una acreditación saca al integrante del umbral. No se evalúa al cambiar el límite, porque la historia habla de operaciones que dejan la deuda en el umbral. No se modificaron controllers, DTOs, OpenAPI ni frontend.

| Ubicación    | Archivos                                               | Propósito                                                                                                                                                                                                          |
| ------------ | ------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| backend/...  | DebtAlertLevel.java                                    | Enumera `NONE`, `WARNING` y `LIMIT_REACHED`, calcula el nivel desde saldo/límite/umbral y define la comparación de severidad.                                                                                      |
| backend/...  | DebtThresholdEvaluatedEvent.java                       | Evento con el resultado de la evaluación: integrante, saldo, límite, deuda y nivel.                                                                                                                                 |
| backend/...  | DebtAlertService.java                                  | Lee el saldo del grupo y el límite, aplica el umbral configurado y publica el evento.                                                                                                                             |
| backend/...  | DebtThresholdNotification.java                         | Escucha el evento, decide si corresponde enviar, arma el correo y registra el envío.                                                                                                                              |
| backend/...  | GroupMember.java                                       | Incorpora `lastDebtAlertLevel` y `lastDebtAlertSentAt` y encapsula la máquina de estados de la deduplicación.                                                                                                    |
| backend/...  | NotificationMailService.java                           | `sendNotification` devuelve `boolean` para que el listener sepa si el correo efectivamente fue enviado.                                                                                                          |
| backend/...  | RewardServiceImpl.java                                 | Evalúa la deuda del integrante después de registrar un canje.                                                                                                                                                      |
| backend/...  | TransferServiceImpl.java                               | Evalúa emisor y receptor, y valida el límite contra el saldo del grupo en lugar del saldo global del usuario.                                                                                                    |
| backend/...  | TaskPointsService.java                                 | Evalúa a cada participante al acreditar puntos, permitiendo el reset del aviso.                                                                                                                                    |
| backend/...  | application.properties                                | Define `app.debt.alert-threshold` con valor por defecto `0.8`.                                                                                                                                                    |
| backend/...  | DebtAlertLevelTest.java / DebtAlertServiceTest.java    | Cubren los bordes del 80 % y del límite exacto, y el evento publicado con saldo, límite y deuda.                                                                                                                  |
| backend/...  | DebtThresholdNotificationTest.java                     | Cubren deduplicación, escalada al límite, reset y reintento ante fallo de correo.                                                                                                                                 |
| backend/...  | DebtAlertIntegrationTest.java                          | Verifica de punta a punta el aviso al 80 %, la ausencia de duplicados y el texto del aviso al llegar al límite.                                                                                                   |
| docs/...     | casos-de-prueba-qa.md                                  | Registra los casos QA de umbral, deduplicación y límite exacto con sus tests asociados.                                                                                                                           |

### Decisiones de diseño

##### 1. Niveles en lugar de un único flag de "ya avisé"

* **Contexto:** el segundo criterio prohíbe repetir el aviso mientras se siga sobre el umbral, pero el tercero exige un aviso especial al alcanzar exactamente el límite.
* **Decisión:** se modela la alerta como una máquina de estados de tres niveles (`NONE`, `WARNING`, `LIMIT_REACHED`) y se envía sólo al subir de nivel.
* **Alternativas consideradas:** un único booleano `alertSent` habría impedido el aviso del límite o habría requerido una excepción ad-hoc; un `Set` de avisos enviados por operación habría duplicado información ya derivable del saldo.
* **Motivo de la decisión:** respeta los tres criterios sin contradicciones y deja el comportamiento determinado por la relación entre deuda, límite y umbral.

##### 2. Evaluación desacoplada mediante eventos

* **Contexto:** existen varias operaciones que cambian el saldo y ya había un pipeline `event → @EventListener → NotificationMailService` de SCRUM-152.
* **Decisión:** `DebtAlertService` sólo evalúa y publica `DebtThresholdEvaluatedEvent`; `DebtThresholdNotification` se encarga del correo.
* **Alternativas consideradas:** inyectar `NotificationMailService` directamente en cada servicio de negocio, o hacer un servicio que consulte periódicamente los saldos.
* **Motivo de la decisión:** reutiliza la arquitectura existente, mantiene a los servicios de negocio enfocados en su regla y evita un nuevo proceso programado para algo que puede evaluarse en el momento de la operación.

##### 3. Persistencia del último aviso en `GroupMember`

* **Contexto:** la deduplicación debe sobrevivir a nuevas peticiones y reiniciarse cuando el integrante reduce su deuda.
* **Decisión:** se guardan `lastDebtAlertLevel` y `lastDebtAlertSentAt` en la entidad `GroupMember`, y `observeDebtAlert` los actualiza: resetea en `NONE`, baja el nivel cuando la deuda retrocede a `WARNING` y no hace nada dentro del mismo nivel.
* **Alternativas consideradas:** una tabla de historial de avisos o una caché en memoria.
* **Motivo de la decisión:** el estado pertenece a la relación integrante-grupo, es consultado por el mismo listener que decide el envío y no agrega una tabla ni infraestructura nueva.

##### 4. Retorno booleano del servicio de correo

* **Contexto:** `NotificationMailService` ya capturaba `MailException` y sólo registraba un warning, por lo que el listener no podía saber si el aviso se envió.
* **Decisión:** `sendNotification` devuelve `true` cuando `mailSender.send` termina correctamente y `false` cuando el usuario está deshabilitado o falla el envío; el listener sólo persiste el aviso cuando devuelve `true`.
* **Alternativas consideradas:** propagar la excepción y romper la operación que ya se había completado, o marcar el aviso igualmente y asumir la pérdida.
* **Motivo de la decisión:** evita perder una alerta por un fallo transitorio de correo, sin afectar la operación que disparó la evaluación.

##### 5. Límite aplicado al saldo del grupo en transferencias

* **Contexto:** al evaluar la deuda se usa el saldo dentro del grupo, pero la validación previa de transferencias usaba `User.balance`, un saldo global que no siempre coincide.
* **Decisión:** la validación usa `settlementService.calculateCurrentPoints(senderMember)` y el `debtLimit` del grupo; `GroupMemberSettlementService` y `DebtAlertService` pasan a formar parte de `TransferServiceImpl`.
* **Alternativas consideradas:** mantener la validación global y aceptar que la alerta y el rechazo se basen en saldos distintos.
* **Motivo de la decisión:** alinea el rechazo de la operación con la misma fuente de verdad usada para el aviso, de modo que no se rechace una transferencia que deja la deuda dentro del límite ni se permita una que la excede.
