# Categorías de tareas y cooldown de envíos
> **SCRUM-29**
> **SCRUM-96**

Las categorías organizan las tareas de un grupo y son la unidad de configuración del cooldown. Cada grupo nace con una categoría por defecto, `Tareas del hogar` (`GroupServiceImpl.DEFAULT_TASK_CATEGORY`), y el administrador puede crear y editar las suyas desde la pantalla de configuración del grupo (`/groups/:id/config`, `GroupConfigScreen`), mediante el formulario `CategoryFormScreen` (`/groups/:id/config/categories/new` y `/groups/:id/config/categories/:categoryName/edit`).

Una categoría tiene dos reglas opcionales:

| Regla | Significado |
| --- | --- |
| `maxSubmissions` | Cantidad máxima de envíos que una persona puede realizar dentro de la ventana de cooldown. |
| `cooldown` | Ventana de tiempo (ISO-8601) en la que se cuenta esos envíos. |

Si la categoría define ambas reglas, el cooldown queda **habilitado**: una persona que ya alcanzó `maxSubmissions` envíos dentro de la ventana no puede enviar más tareas de esa categoría y la API responde `429 Too Many Requests`. Si no define ninguna de las dos, la categoría no impone ningún límite.

El control se aplica en el envío de una tarea (`POST /tasks/{taskId}/submissions`), dentro de `TaskServiceImpl.submitTaskWithUser`: antes de persistir la entrega, cuenta los envíos del usuario en la categoría dentro de la ventana y, si el límite se alcanzó, lanza `SubmissionCooldownException`.

## Archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/groupcategory/` | `GroupCategory.java`, `GroupCategoryMapper.java` | Entidad de dominio: nombre, `maxSubmissions`, `cooldown` y la bandera `isCooldownEnabled()`. |
| `schemas/groupcategory/` | `CreateGroupCategoryDTO.java`, `ModifyGroupCategory.java`, `GroupCategoryDTO.java` | Contratos de entrada y salida; la duración se transporta como `java.time.Duration` en formato ISO-8601. |
| `controllers/` | `GroupCategoryController.java` | Rutas HTTP `/groups/{groupId}/categories` y `/groups/{groupId}/categories/{categoryName}`. |
| `services/` | `GroupServiceImpl.java` | Creación, edición y consulta de categorías; exige rol `ADMIN` para escribir. |
| `services/repositories/` | `TaskSubmissionRepository.java` | Consulta de conteo de envíos por categoría, persona y ventana temporal. |
| `model/task/submission/` | `SubmissionCooldownException.java` | Error de dominio que se traduce a `429`. |
| `common/` | `ProblemType.java`, `exception/RateLimitedException.java` | Tipo de problema `urn:product-example:problem:submission-cooldown` y soporte de `Retry-After`. |
| `config/` | `GlobalControllerExceptionHandler.java`, `JpaAuditingConfig.java` | Traducción de `RateLimitedException` a `429` y auditoría de `createdAt` (usada por el conteo). |
| `frontend/src/screens/` | `CategoryFormScreen.tsx`, `GroupConfigScreen.tsx` | Formulario de alta/edición y listado de categorías del grupo. |

## API

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `GET /groups/{groupId}/categories` | Requiere JWT; lectura exige ser miembro del grupo. | Lista las categorías del grupo con su `maxSubmissions` y `cooldown`. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no pertenece al grupo. |
| `GET /groups/{groupId}/categories/{categoryName}` | Requiere JWT; lectura exige ser miembro del grupo. | Devuelve la categoría indicada. El nombre se busca sin distinguir mayúsculas. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe esa categoría en el grupo. |
| `POST /groups/{groupId}/categories` | Requiere JWT; solo un `ADMIN` del grupo. | Crea una categoría. Recibe `{"name":"...","maxSubmissions":3,"cooldown":"PT1H"}`. <br/>Responde `201` con la cabecera `Location`. | `400 Bad Request`: el nombre no cumple el patrón alfanumérico de 3 a 32 caracteres.<br/>`401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no es administrador del grupo.<br/>`409 Conflict`: ya existe una categoría con ese nombre en el grupo. |
| `PATCH /groups/{groupId}/categories/{categoryName}` | Requiere JWT; solo un `ADMIN` del grupo. | Actualiza los campos enviados de la categoría. <br/>Responde `200`. | `400 Bad Request`: los campos enviados no son válidos.<br/>`401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no es administrador del grupo.<br/>`404 Not Found`: no existe esa categoría en el grupo.<br/>`409 Conflict`: el nuevo nombre ya lo usa otra categoría del grupo. |
| `POST /tasks/{taskId}/submissions` | Requiere JWT; envío exige ser miembro del grupo. | Envía la tarea. Si la categoría tiene cooldown activo y el usuario alcanzó el límite, no se crea la entrega. | `403 Forbidden`: el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe la tarea.<br/>`409 Conflict`: la tarea no está activa o ya hay una entrega pendiente.<br/>`429 Too Many Requests`: el usuario alcanzó el máximo de envíos de la categoría dentro de la ventana de cooldown. |

## Decisiones de diseño

### 1. La categoría es la unidad de configuración del cooldown

- **Contexto:** el cooldown regula un tipo de trabajo del grupo (por ejemplo, no enviar más de una tarea de limpieza por día), y ese criterio es compartido por muchas tareas.
- **Decisión:** guardar `maxSubmissions` y `cooldown` en `GroupCategory`. Cada `Task` referencia su categoría mediante la clave compuesta `(group_id, category)`, por lo que hereda las reglas sin repetirlas.
- **Alternativas consideradas:**
    - Guardar el cooldown en la tarea: obligaría al administrador a configurar la misma regla en cada tarea, y las reglas podrían quedar inconsistentes entre tareas equivalentes.
- **Motivo de la decisión:** la categoría es el único lugar donde se define la política y donde se la cambia; las tareas quedan desacopladas de la configuración de límites.

### 2. `cooldown` y `maxSubmissions` se guardan juntos o no se guardan

- **Contexto:** un cooldown sin límite de envíos no dice nada (¿cuántos se permiten?), y un límite sin ventana no puede distinguirse de una cuota total.
- **Decisión:** la entidad expone ambos valores como `Optional` y una restricción `CHECK` en la tabla (`group_category_cooldown_iff_max_submissions`) obliga a que estén ambos presentes o ambos ausentes. `isCooldownEnabled()` exige las dos condiciones.
- **Alternativas consideradas:**
    - Permitir un cooldown sin `maxSubmissions`: la categoría quedaría sin efecto real o con un límite implícito difícil de explicar.
    - Permitir `maxSubmissions` sin cooldown: se convertiría en un tope vitalicio y no en un límite por ventana.
- **Motivo de la decisión:** la base de datos garantiza que nunca exista una categoría a medio configurar, y el código no necesita tratar el caso mixto.

### 3. La ventana de cooldown es móvil

- **Contexto:** hay que decidir qué envíos cuentan para el límite.
- **Decisión:** se cuentan los envíos creados en los últimos `cooldown` minutos (`ts.createdAt > now - cooldown`). La ventana se recalcula en cada intento, sin estado adicional.
- **Alternativas consideradas:**
    - Guardar `cooldownUntil` o `nextAllowedAt` por persona y categoría: requiere mantener un contador externo que se desincroniza si alguien edita la categoría o si se borran envíos.
    - Ventanas fijas (por hora o por día calendario): simplifica el conteo, pero castiga al usuario que envía dos veces justo en el borde entre dos ventanas.
- **Motivo de la decisión:** el conteo sobre `createdAt` no requiere estado auxiliar ni tareas de limpieza, y el límite se relaja de forma natural a medida que los envíos antiguos salen de la ventana.

### 4. El límite se aplica por persona y por categoría

- **Contexto:** el cooldown es una restricción de la carga de trabajo de cada integrante, no del grupo ni de una tarea puntual.
- **Decisión:** la consulta `countSubmissionsByCategoryAndSubmitter_UserIdAndCreatedAtAfter` cuenta los envíos de la persona (`ts.submitter.user.id`) en todas las tareas de la categoría, sin importar en qué tarea se realizaron.
- **Alternativas consideradas:**
    - Limitar por tarea: permitiría acumular N envíos en cada tarea de la categoría, que es justamente lo que la categoría quiere evitar.
    - Limitar por grupo: una sola categoría sin límite dejaría al grupo sin control sobre el resto.
- **Motivo de la decisión:** el conteo recorre `GroupCategory → tasks → submissions`, de modo que una persona que envía a tres tareas distintas de la misma categoría consume un único presupuesto.

### 5. El control se hace en el servicio, antes de persistir la entrega

- **Contexto:** el cooldown es una regla de negocio que debe cumplirse siempre, sin importar desde dónde se envíe la tarea.
- **Decisión:** la validación vive en `TaskServiceImpl.submitTaskWithUser`, después de comprobar membresía, estado de la tarea y entrega pendiente, y antes de guardar la entrega y el archivo de evidencia.
- **Alternativas consideradas:**
    - Un disparador en la base de datos: movería una regla de negocio a la base y complicaría los tests y los mensajes de error.
    - Validar en el controlador: dejaría la regla fuera de alcance para otros caminos de envío.
- **Motivo de la decisión:** la regla queda en la capa de dominio y, cuando rechaza, no se crea la entrega ni se almacena el archivo de evidencia asociado.

### 6. El rechazo se traduce a `429 Too Many Requests`

- **Contexto:** cuando una persona alcanza el límite, la respuesta debe distinguir ese caso de un conflicto de estado.
- **Decisión:** `SubmissionCooldownException` extiende `RateLimitedException` y `GlobalControllerExceptionHandler` la traduce a `429` con `application/problem+json` (`RateLimitedProblemDetail`, tipo `urn:product-example:problem:submission-cooldown`). La clase base admite un `retryAfterSeconds` opcional que, si está presente, se devuelve en la cabecera `Retry-After`.
- **Alternativas consideradas:**
    - `409 Conflict`: es la respuesta usada para "la tarea no está activa" o "ya hay una entrega pendiente"; la petición de un usuario que ya alcanzó su límite es válida, sólo que está limitada en el tiempo.
    - `400 Bad Request`: sugeriría que el cliente envió algo mal, cuando la petición es correcta.
- **Motivo de la decisión:** `429` es el código con semántica estándar para límites de frecuencia, y la cabecera `Retry-After` permite al cliente saber cuándo reintentar.

### 7. La duración se transporta en ISO-8601, pero el administrador la define en cantidad y unidad

- **Contexto:** el backend modela la ventana como `java.time.Duration` y la expone en la API como texto ISO-8601 (`PT1H`, `P1D`), mientras que el usuario final piensa en "cada 2 horas" o "cada 3 días".
- **Decisión:** los DTOs usan `Duration` (serializado como ISO-8601) y `CategoryFormScreen` separa la cantidad del período en dos campos (`cooldownAmount` y `cooldownUnit`), convirtiendo a ISO-8601 en el envío y viceversa al leer una categoría existente.
- **Alternativas consideradas:**
    - Exponer la duración como número de minutos: obliga al cliente a convertir unidades y no permite expresar meses con precisión.
    - Pedir la cadena ISO-8601 directamente en el formulario: los usuarios no conocen ese formato y los errores de tipeo son frecuentes.
- **Motivo de la decisión:** el contrato de la API queda estándar y autodescriptivo, y la interfaz mantiene un formulario al lenguaje del usuario.

### 8. La categoría se identifica por nombre dentro del grupo

- **Contexto:** las categorías se nombran y se renombran, y las tareas guardan a qué categoría pertenecen.
- **Decisión:** la clave natural es `(group_id, name)`, con restricción única en la tabla. `Task` guarda la columna `category` y la clave foránea compuesta `(group_id, category) → group_category(group_id, name)`, recreada en `import.sql` con `ON UPDATE CASCADE` y `ON DELETE RESTRICT`. La API expone la categoría por su nombre (`/categories/{categoryName}`) y las búsquedas ignoran mayúsculas.
- **Alternativas consideradas:**
    - Referenciar la categoría por su ID numérico: obligaría a resolver el nombre a un ID en cada endpoint y perdería la actualización en cascada al renombrar.
- **Motivo de la decisión:** el nombre es el identificador natural que ya usa la API y en la interfaz; la cascada mantiene coherentes las tareas cuando el administrador renombra una categoría.

### 9. Configurar categorías es una tarea del administrador

- **Contexto:** las reglas de cooldown afectan la carga de trabajo de todo el grupo.
- **Decisión:** `GroupService.createGroupCategoryAsDTO` y `updateGroupCategoryAsDTO` exigen rol `ADMIN` mediante `requireAdmin`; las lecturas sólo exigen ser miembro del grupo.
- **Alternativas consideradas:**
    - Permitir que cualquier miembro configure categorías: cualquier integrante podría relajar o endurecer las reglas que lo afectan a él y a los demás.
- **Motivo de la decisión:** la configuración de límites es una decisión de organización del grupo, y los administradores son quienes la gestionan en el resto del módulo de grupos.
