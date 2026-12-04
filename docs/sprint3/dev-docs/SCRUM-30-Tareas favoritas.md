# Tareas favoritas

> **SCRUM-30**

Cada integrante puede marcar tareas del grupo como favoritas y verlas en una lista propia, con los datos necesarios para crear una tarea nueva a partir de ellas sin completar el formulario de cero.

## API

| Método y ruta | Descripción | Errores |
| --- | --- | --- |
| `GET /groups/{groupId}/favorites` | Mis favoritas en el grupo, de la última agregada a la primera (`200`). | `403` no es integrante · `404` grupo inexistente |
| `PUT /groups/{groupId}/favorites/{taskId}` | Marca la tarea como favorita (`204`). | `403` no es integrante · `404` grupo o tarea inexistente, de otro grupo o borrada |
| `DELETE /groups/{groupId}/favorites/{taskId}` | Quita la marca de favorita (`204`). La tarea no se borra. | `403` no es integrante · `404` grupo inexistente |

## Decisiones de diseño

### 1. Los favoritos son de cada integrante

- **Contexto:** dos integrantes del mismo grupo pueden querer favoritas distintas.
- **Decisión:** entidad `FavoriteTask` que une un `GroupMember` con una `Task` (tabla `favorite_tasks`).
- **Alternativas:** un campo `favorite` en `Task`.
- **Motivo:** con un campo en la tarea, si un integrante la marca, queda marcada para todos.

### 2. Marcar con `PUT` y desmarcar con `DELETE`

- **Contexto:** la API necesita una forma de marcar y otra de desmarcar.
- **Decisión:** la URL `/favorites/{taskId}` representa "esta tarea en mis favoritos". `PUT` la crea y `DELETE` la quita. `DELETE` borra solo la marca, no la tarea.
- **Alternativas:**
  - `PUT` con body `{ "favorite": true/false }`.
  - Un único endpoint que alterne entre marcada y desmarcada (*toggle*).
- **Motivo:**
  - Un `PUT` que borra contradice su significado, que es crear o reemplazar.
  - El *toggle* no es idempotente: con un doble clic la marca se pone y se saca.
  - Es la misma convención que usa GitHub para las estrellas de los repositorios.

### 3. Las operaciones son idempotentes

- **Contexto:** el usuario puede hacer doble clic, o el front puede reintentar una request.
- **Decisión:** marcar una tarea que ya es favorita, o desmarcar una que no lo es, responde `204` sin hacer nada.
- **Motivo:** el resultado es el que el usuario quería, así que no tiene sentido devolver un error.

### 4. En la base de datos

- **Contexto:** dos requests simultáneas podrían pasar las dos el chequeo de "ya existe" del servicio.
- **Decisión:** *unique constraint* `uk_favorite_member_task` sobre `(member_id, task_id)`.
- **Motivo:** la base rechaza el duplicado aunque el chequeo del servicio falle por concurrencia.

### 5. Validación de la tarea

- **Decisión:** solo se puede marcar una tarea que exista, sea del mismo grupo y no esté borrada. En cualquier otro caso responde `404`.
- **Motivo:** sin esta validación, cambiando el número en la URL se podría marcar una tarea de otro grupo.

### 6. Tareas borradas

- **Contexto:** el borrado se realiza marcando a la tarea como tal (`deletedAt`), así que el favorito puede seguir existiendo.
- **Decisión:** el listado filtra las tareas borradas. Si la tarea se borra físicamente, `@OnDelete(CASCADE)` borra sus favoritos.
- **Motivo:** el usuario no tiene que ver favoritas que ya no puede usar.

### 7. El listado devuelve los datos del formulario

- **Decisión:** `FavoriteTaskDTO` trae título, categoría, cantidad de participantes, método de aprobación, prioridad, tipo de evidencia y valor actual.
- **Motivo:** el front autocompleta el formulario de crear tarea con una sola request.
