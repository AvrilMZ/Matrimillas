# Eliminación de categorías del grupo

> **SCRUM-109**

El admin (owner) del grupo puede eliminar categorías en desuso. Si la categoría tiene tareas activas o pendientes de revisión, el front pide confirmación antes de borrarla. Al confirmar, todas las tareas de la categoría pasan a **"Sin categoria"**.

## API

| Método y ruta | Descripción | Errores |
| --- | --- | --- |
| `GET /groups/{groupId}/categories/{categoryName}/deletion-preview` | Cantidad de tareas abiertas que se moverían (`200`). | `403` no es admin · `404` grupo o categoría inexistente |
| `DELETE /groups/{groupId}/categories/{categoryName}` | Elimina la categoría y mueve sus tareas a "Sin categoria" (`204`). | `403` no es admin · `404` grupo o categoría inexistente · `409` la usa una regla combo, o es "Sin categoria" con tareas |

## Decisiones de diseño

### 1. Vista previa separada del borrado

- **Contexto:** el pop-up de confirmación solo aparece si hay tareas activas o pendientes de revisión.
- **Decisión:** endpoint `deletion-preview` que devuelve `openTasks`. El front lo consulta, decide si mostrar el pop-up y después llama al `DELETE`.
- **Alternativas:** que el `DELETE` responda `409` si hay tareas y acepte un parámetro `?confirm=true`.
- **Motivo:** es el mismo patrón que ya usa el equipo para salir de un grupo (`leave-preview`). Además, con la alternativa el front tendría que distinguir el `409` de "pedí confirmación" de los `409` de errores reales.

### 2. Qué es una tarea "abierta"

- **Decisión:** una tarea está abierta si está `ACTIVE`, o si está `EXPIRED` pero tiene una entrega `PENDING` (pendiente de revisión). Cada valor de `TaskStatus` responde `isOpen(task)` por sí mismo, y `Task.isOpen()` le delega a su estado.
- **Alternativas:** un `switch` sobre el estado dentro de `Task`.
- **Motivo:** son las tareas que la historia pide avisar. Con polimorfismo, cada estado decide su regla y agregar un estado nuevo no obliga a tocar `Task`. Es el mismo patrón que usa `BonusAction`.

### 3. Se mueven todas las tareas, no solo las abiertas

- **Contexto:** las tareas apuntan a la categoría con una clave foránea `(group_id, category)`.
- **Decisión:** al borrar, **todas** las tareas de la categoría, incluidas las completadas y las borradas, pasan a "Sin categoria".
- **Motivo:** si quedara alguna apuntando a la categoría borrada, la base rechazaría el borrado por la clave foránea, y el historial se perdería.

### 4. "Sin categoria" se crea solo cuando hace falta

- **Decisión:** si la categoría tiene tareas y el grupo todavía no tiene "Sin categoria", se crea en ese momento. Si ya existe, se reutiliza.
- **Motivo:** los grupos que nunca borran una categoría con tareas no ven una categoría vacía de más.

### 5. Se escribe "Sin categoria", sin tilde

- **Contexto:** los nombres de categoría solo aceptan letras sin acento, números y espacios (`ValidationPatterns.ALPHANUMERIC`), también al crear una tarea.
- **Decisión:** el nombre es `Sin categoria`.
- **Motivo:** con tilde, nadie podría crear una tarea nueva en esa categoría (`400`). Si el front lo quiere mostrar con tilde, lo puede hacer al renderizar.

### 6. "Sin categoria" con tareas no se puede borrar

- **Decisión:** `409` si se intenta borrar "Sin categoria" mientras tenga tareas. Vacía se borra como cualquier otra.
- **Motivo:** sus tareas no tendrían a dónde ir.

### 7. Categorías usadas por una regla combo

- **Contexto:** las reglas combo de bonificación también apuntan a una categoría.
- **Decisión:** si una regla combo usa la categoría, el borrado responde `409` y no cambia nada. Primero hay que borrar la regla.
- **Alternativas:**
  - Borrar la regla automáticamente.
  - Pasar la regla a "Sin categoria".
- **Motivo:** borrala le quitaría al grupo un bonus sin avisar, y un combo sobre "Sin categoria" no tiene sentido. Bloquear es lo único que no pierde datos ni cambia reglas sin que el admin lo sepa.

### 8. Primero se mueven las tareas y después se borra la categoría

- **Contexto:** Hibernate ejecuta los borrados por `orphanRemoval` **antes** que las actualizaciones. Si todo se hiciera en un solo paso, intentaría borrar la categoría mientras las tareas todavía la referencian.
- **Decisión:** el servicio mueve las tareas, hace `flush()` y recién después saca la categoría del grupo.
- **Motivo:** asegura el orden correcto en la base. Lo cubre un test de integración, que hace el borrado contra la base real.
