# Actividades con cupo, participantes y reparto de puntos

## Creación de actividad con cupo máximo

La creación de una actividad comienza en `TaskServiceImpl.createTask`, usando `CreateTaskDTO`. El DTO recibe `maxParticipants` de forma opcional: si viene nulo, se usa `1`. También recibe `initialValue` como `Long` opcional, con valor por defecto `5`; esto corrige el problema por el cual el body de creación no se tomaba como válido cuando se omitía ese campo.

El constructor de `Task` valida que `maxParticipants` sea mayor o igual a `1` y agrega al creador como primer participante. Para eso utiliza `TaskParticipant`, que relaciona la tarea con el `GroupMember` del creador y registra `assignedAt`. La colección `participantAssignments` queda ordenada por `assignedAt ASC`, lo que luego define el orden de reparto del resto de los puntos.

## Asignación de participantes

La asignación se expone mediante `POST /tasks/{taskId}/participants`, con un `AssignTaskParticipantDTO`. El campo `username` es opcional:

- Si `username` es nulo o coincide con el usuario autenticado, la operación es una autoasignación.
- Si `username` corresponde a otro usuario, se exige que quien asigna sea el creador de la tarea. En caso contrario, `TaskServiceImpl.assignParticipantWithUser` lanza `MissingPermissionsException`, que se traduce en `403 Forbidden`.

Antes de persistir, el servicio valida que el participante no esté duplicado, que se haya cumplido el cooldown de la categoría y que exista cupo disponible. La incorporación efectiva se realiza con `Task.addParticipant`. Si `participantAssignments.size() >= maxParticipants`, `addParticipant` devuelve `false` y el servicio lo traduce en `ConflictException`, respondiendo `409 Conflict`.

## Cooldown por categoría

`TaskServiceImpl.ensureCategoryCooldownElapsed` busca la última asignación del participante en la categoría mediante `TaskParticipantRepository`, calcula `assignedAt + cooldown` y, si todavía no se cumplió, lanza un `ConflictException` con el tiempo restante formateado.

Este control también se aplica al creador al crear la actividad, porque queda asignado automáticamente como primer participante. El cooldown de asignación se informa como `409 Conflict`. En cambio, `SubmissionCooldownException` se marca explícitamente con `@ResponseStatus(TOO_MANY_REQUESTS)` para representar el cooldown de entrega y no confundirlo con el de asignación.

## Control de cupo en entregas

`TaskServiceImpl.submitTaskWithUser` compara `task.getParticipants().size()` contra `task.getMaxParticipants()` antes de guardar la submission. Si se superó el cupo, lanza `ConflictException` y no persiste la evidencia.

## Reparto de puntos

El reparto se ejecuta cuando la submission queda aprobada, ya sea de forma automática o mediante review. `TaskServiceImpl.distributePointsIfApproved` actúa como helper y ejecuta el reparto una sola vez, usando el flag `pointsDistributed` para evitar duplicaciones.

`Task.distributePoints` divide los puntos y reparte el resto entre los primeros participantes según `assignedAt ASC`. Cada participante recibe sus puntos mediante `TaskParticipant.awardPoints`. Luego se guarda la tarea actualizada.

## Exposición al frontend

`TaskMapper.mapToDTO` agrega al `TaskDTO`:

- `maxParticipants`
- `participants`, como lista de `TaskParticipantDTO`
- `creatorUsername`

`TaskParticipantDTO` expone `username` y `pointsAwarded`. En `TaskDTO`, `maxParticipants` y `participants` quedan marcados como requeridos.

En el frontend:

- `TaskCreateScreen.tsx` agrega el campo `maxParticipants` con default `1`, envía `maxParticipants` al backend y envía `initialValue: 5`.
- `TaskDetailsScreen.tsx` obtiene miembros y usuario actual, usa `assignParticipant`, envía `{}` para autoasignación y `{ username }` para asignar a otro. Invalida la query de tareas después de asignar y muestra el error de la API.
- `TaskDetails.tsx` muestra participantes/cupo y los puntos de cada participante, agrega el botón “Join activity” y, si el usuario actual es el creador, muestra el selector para asignar a otro miembro.
- `TaskCatalog.tsx` completa las plantillas con `creatorUsername`, `maxParticipants` y `participants`.
- `TaskSubmitScreen.tsx` muestra el mensaje concreto devuelto por el backend en lugar de un error genérico.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/task/` | `Task.java` | Agrega `maxParticipants`, `participantAssignments` y `pointsDistributed`; incorpora `addParticipant`, `getParticipants` y `distributePoints`; valida el cupo y agrega al creador como primer participante. |
| `model/task/` | `TaskParticipant.java` | Entidad intermedia entre `Task` y `GroupMember`; guarda `assignedAt` y `pointsAwarded`; restricción única `(task_id, group_member_id)`. |
| `model/task/` | `TaskMapper.java` | Agrega al `TaskDTO` el cupo máximo, los participantes con sus puntos y el username del creador. |
| `model/task/submission/` | `SubmissionCooldownException.java` | Marcada con `@ResponseStatus(TOO_MANY_REQUESTS)` para diferenciarla del cooldown de asignación. |
| `services/` | `TaskService.java` | Agrega `assignParticipantWithUser` y el `ConflictException` correspondiente. |
| `services/` | `TaskServiceImpl.java` | Implementa creación con cupo por defecto, asignación, validación de permisos, cooldown, cupo, bloqueo de entregas y reparto de puntos. |
| `services/repositories/` | `TaskParticipantRepository.java` | Query para obtener la última asignación de un participante en una categoría. |
| `services/repositories/` | `TaskRepository.java` | Agrega `findByIdForUpdate` para recuperar la tarea dentro de asignación/reparto. |
| `services/repositories/` | `GroupMemberRepository.java` | Agrega `findByIdForUpdate` para recuperar el miembro antes de asignarlo. |
| `schemas/task/` | `AssignTaskParticipantDTO.java` | Body del endpoint de asignación; `username` opcional para autoasignación. |
| `schemas/task/` | `CreateTaskDTO.java` | `maxParticipants` opcional con default `1`; `initialValue` pasa de `long` a `Long` con default `5`. |
| `schemas/task/` | `TaskDTO.java` | Agrega `maxParticipants`, `participants` y `creatorUsername`; marca los dos primeros como requeridos. |
| `schemas/task/` | `TaskParticipantDTO.java` | Expone `username` y `pointsAwarded`. |
| `controllers/` | `TaskRestController.java` | Agrega `POST /tasks/{taskId}/participants` y documenta respuestas `200`, `403`, `404` y `409`. |
| `screens/` | `TaskCreateScreen.tsx`, `TaskDetailsScreen.tsx`, `TaskSubmitScreen.tsx` | Ajustes de creación, asignación, visualización y mensajes de error. |
| `components/` | `TaskDetails.tsx`, `TaskCatalog.tsx` | Muestra cupo, participantes y puntos; agrega acciones de asignación. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Crear una actividad con cupo máximo de participantes, incluyendo al creador | `createTask` toma `maxParticipants`, usa `1` si viene nulo y construye `Task`. El constructor valida que sea `>= 1` y agrega al creador como primer participante. |
| Autoasignarse a una actividad con cupo disponible | `assignParticipantWithUser` resuelve el objetivo como el propio usuario si `username` es nulo o igual al autenticado; valida cooldown y cupo; agrega con `Task.addParticipant`. |
| El creador puede asignar a otro miembro; un no-creador no puede hacerlo | Si `username` no es el del asignador, se exige que `task.getCreator()` sea el asignador. Si no, `MissingPermissionsException`. El endpoint es `POST /tasks/{taskId}/participants`. |
| No superar el cupo máximo | `Task.addParticipant` devuelve `false` si `participantAssignments.size() >= maxParticipants`; el service lo traduce a `ConflictException` → `409`. |
| No asignar durante el cooldown de la categoría y mostrar el tiempo restante | `ensureCategoryCooldownElapsed` calcula `assignedAt + cooldown` y lanza `ConflictException` con el tiempo restante formateado. También aplica al creador al crear la actividad. |
| No guardar una entrega si se superó el cupo de participantes | `submitTaskWithUser` compara participantes contra cupo antes de guardar; si se superó, lanza `ConflictException` y no persiste la evidencia. |
| Repartir los puntos equitativamente al completarse la actividad, con el resto en orden de asignación | `distributePointsIfApproved` se ejecuta al aprobarse la submission. `Task.distributePoints` divide los puntos y reparte el resto entre los primeros participantes según `assignedAt ASC`. |
| Exponer participantes, cupo y puntos al frontend | `TaskMapper.mapToDTO` agrega `maxParticipants`, la lista de `TaskParticipantDTO` y `creatorUsername`. |

## API

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `POST /tasks` | Requiere JWT. | Crea una actividad. Acepta `maxParticipants` opcional con default `1` e `initialValue` opcional con default `5`. El creador queda como primer participante. | `400 Bad Request`: datos inválidos, por ejemplo cupo menor que `1`. <br/>`401 Unauthorized`: no se envió un JWT válido. |
| `POST /tasks/{taskId}/participants` | Requiere JWT. El usuario autenticado puede autoasignarse; para asignar a otro debe ser el creador. | Recibe `{"username":"..."}` o `{}`. Si `username` se omite o coincide con el usuario autenticado, es autoasignación. Si es otro usuario, solo el creador puede hacerlo. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido. <br/>`403 Forbidden`: un no-creador intenta asignar a otro miembro. <br/>`404 Not Found`: no existe la tarea o el miembro. <br/>`409 Conflict`: no hay cupo, el participante ya está asignado o no se cumplió el cooldown de la categoría. |
| Endpoints existentes de entrega y review | Requieren JWT. | Conservan sus rutas actuales. Esta scrum ajusta su comportamiento interno para bloquear entregas cuando se superó el cupo y para distribuir puntos cuando la submission queda aprobada. | `409 Conflict`: se superó el cupo de participantes al entregar. <br/>`429 Too Many Requests`: cooldown de entrega (`SubmissionCooldownException`). |

## Decisiones de diseño

### 1. El cupo máximo vive en `Task` y los participantes en una entidad intermedia

- **Contexto:** una actividad necesita un cupo máximo y una lista de participantes con información propia, como fecha de asignación y puntos obtenidos.
- **Decisión:** guardar `maxParticipants` en `Task` y representar cada participación con `TaskParticipant`, incluyendo `assignedAt`, `pointsAwarded` y una restricción única por tarea y miembro.
- **Alternativas consideradas:**
    - **Guardar solo una lista de usuarios en `Task`:** no ofrecería un lugar natural para la fecha de asignación ni para los puntos otorgados.
- **Motivo de la decisión:** la participación tiene datos y reglas propias; modelarla como entidad permite evitar duplicados y ordenar el reparto de puntos por `assignedAt`.

### 2. El creador es el primer participante

- **Contexto:** el creador de una actividad también debe ocupar un lugar dentro del cupo y participar del reparto de puntos.
- **Decisión:** el constructor de `Task` agrega automáticamente al creador como primer `TaskParticipant`.
- **Alternativas consideradas:**
    - **No incluir al creador como participante:** dejaría incompleto el cupo y el reparto de puntos, y obligaría a tratar al creador como un caso especial.
- **Motivo de la decisión:** el creador queda incluido desde el inicio en las mismas reglas de cupo, cooldown y puntos que los demás participantes.

### 3. La autoasignación y la asignación por terceros tienen permisos distintos

- **Contexto:** un usuario debe poder sumarse a una actividad, pero no debería poder asignar arbitrariamente a otras personas.
- **Decisión:** permitir que cualquier usuario autenticado se autoasigne; exigir que solo el creador pueda asignar a otro miembro.
- **Alternativas consideradas:**
    - **Permitir que cualquier miembro asigne a otros:** facilitaría llenar cupos con personas que no lo solicitaron y ampliaría demasiado los permisos.
- **Motivo de la decisión:** se mantiene la autonomía para unirse y se reserva la asignación de terceros al creador.

### 4. El cooldown se valida también al crear la actividad

- **Contexto:** el creador queda asignado automáticamente, por lo que podría eludir el cooldown de la categoría si no se validara en la creación.
- **Decisión:** aplicar `ensureCategoryCooldownElapsed` tanto en la asignación como en la creación, y reportar el tiempo restante en el `ConflictException`.
- **Alternativas consideradas:**
    - **Validar cooldown solo en asignaciones explícitas:** el creador podría participar repetidamente en la misma categoría sin respetar la espera.
- **Motivo de la decisión:** la regla se aplica de forma uniforme a todos los participantes.

### 5. El cupo se controla en la entidad y antes de guardar una entrega

- **Contexto:** una actividad no debe superar su cupo ni aceptar entregas cuando la cantidad de participantes ya es inconsistente.
- **Decisión:** `Task.addParticipant` rechaza el exceso de cupo y `submitTaskWithUser` bloquea la entrega si detecta que se superó el máximo.
- **Alternativas consideradas:**
    - **Validar solo en el servicio:** dejaría a `Task` sin una regla propia de dominio y permitiría estados inválidos si se usara desde otro flujo.
- **Motivo de la decisión:** se refuerza la invariante en el modelo y se evita persistir evidencias en un estado inconsistente.

### 6. La identidad del asignador proviene de la autenticación

- **Contexto:** la autoasignación y la asignación por parte del creador deben atribuirse a usuarios concretos.
- **Decisión:** obtener el usuario autenticado desde `Authentication`. El `username` del body solo se usa para que el creador indique a otro destinatario; no reemplaza la identidad del asignador.
- **Alternativas consideradas:**
    - **Recibir el username del asignador en el body:** permitiría intentar actuar en nombre de otra persona.
- **Motivo de la decisión:** los permisos se evalúan contra la sesión autenticada y no contra datos elegidos por el cliente.
