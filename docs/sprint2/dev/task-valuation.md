# Valoración de tareas
> **SCRUM-95**

La valoración de tareas es el mecanismo por el cual los integrantes de un grupo le ponen un puntaje a una actividad. Ese puntaje es el valor de la tarea: la media de las valoraciones que receberam sus integrantes. Sirve para que el esfuerzo de cada tarea tenga un número asociado y, más adelante, ese número se reparte como puntos entre quienes participaron en ella.

Cada tarea nace con una valuacion: al crearla, su creador aporta una valoración inicial (`initialValue`, por defecto `5`). Después, cada miembro del grupo puede valuar la tarea y cambiar su voto tantas veces como quiera, mientras la tarea siga activa y la ventana de votación esté abierta. La media se expone en `TaskDTO.averageValuation`, se ve en la lista de actividades y, una vez por hora, se congela en el histórico de la tarea.

El histórico se dibuja como un gráfico en la pantalla de detalle de la actividad (`TaskValuationGraph`), que muestra cómo fue evolucionando el valor de la tarea a lo largo del tiempo.

## Modelo de valoración

| Concepto | Dónde vive | Qué representa |
| --- | --- | --- |
| Valoración vigente | `TaskValuation` | El voto de un miembro sobre una tarea. Clave natural `(task_id, member_id)`, por lo que cada persona tiene como máximo un voto por tarea. |
| Valoración histórica | `HistoricalTaskValuation` | El promedio de la tarea congelado en un instante de cierre. Clave natural `(task_id, closing_time)`. |
| Promedio | `Task.getAverageValuation()` | La suma de los puntajes dividida por la cantidad de votos, con división entera. |
| Puntos | `TaskParticipant.pointsAwarded` | Los puntos que le tocaron a cada participante cuando se repartió el valor de la tarea. |

`Task.setValuation(miembro, puntaje)` resuelve las dos operaciones en un solo método: si el miembro ya votó, actualiza su voto; si no, agrega una valoración nueva. `Task.getValuations()` expone la colección como lista inmutable.

## Ventana de votación y cierre horario

La votación no está abierta todo el tiempo. `TaskServiceImpl.createOrUpdateTaskValuation` rechaza la operación cuando el minuto actual es 55 o superior: los últimos cinco minutos de cada hora quedan cerrados.

El cierre se materializa con una tarea programada, `@Scheduled(cron = "50 * * * * *")`, que corre al minuto 50 de cada hora y toma todas las tareas activas, calcula su promedio y lo guarda como una `HistoricalTaskValuation`. Entre el minuto 50 y el minuto 55 la tarea queda congelada: el promedio que se registra es el último valor que los integrantes pudieron modificar.

El ciclo completo de una hora es por tanto:

| Momento | Qué pasa |
| --- | --- |
| `HH:00` a `HH:49` | Votación abierta. Cualquier miembro del grupo puede valuar la tarea. |
| `HH:50` | El planificador congela el promedio de todas las tareas activas en el histórico. |
| `HH:55` a `HH:59` | Votación cerrada. Los intentos de valorar devuelven `409 Conflict`. |

## Archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/task/valuation/` | `TaskValuation.java`, `HistoricalTaskValuation.java` | Entidades de la valoración vigente y de la instantánea histórica. |
| `model/task/` | `Task.java`, `TaskParticipant.java`, `TaskMapper.java` | Votaciones, promedio, reparto de puntos y exposición de `averageValuation` en el DTO. |
| `schemas/task/` | `TaskValuationDTO.java`, `HistoricalTaskValuationDTO.java`, `CreateTaskDTO.java`, `TaskDTO.java` | Body de la valoración, histórico, valor inicial al crear y promedio expuesto. |
| `services/` | `TaskServiceImpl.java` | Votación, cierre programado, consulta del histórico y reparto de puntos. |
| `services/repositories/` | `TaskValuationRepository.java`, `HistoricalTaskValuationRepository.java` | Búsqueda de la valoración de una persona y del histórico de una tarea. |
| `controllers/` | `TaskRestController.java` | Rutas `PUT /tasks/{taskId}/valuations/{username}` y `GET /tasks/{taskId}/valuations`. |
| `config/` | `ProductExampleApplication.java` | Habilita la planificación (`@EnableScheduling`) que ejecuta el cierre horario. |
| `frontend/src/components/` | `TaskValuationGraph/TaskValuationGraph.tsx`, `TaskList/TaskItem.tsx` | Gráfico del histórico en SVG y diálogo de valoración. |
| `frontend/src/screens/` | `TaskDetailsScreen.tsx`, `TaskCreateScreen.tsx` | Monta el gráfico y el valor inicial de la actividad. |

## API

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `PUT /tasks/{taskId}/valuations/{username}` | Requiere JWT; el `username` de la ruta debe coincidir con el usuario autenticado. | Crea o actualiza la valoración del usuario para la tarea. Recibe `{"value": 5}`. <br/>Responde `200` sin cuerpo. | `400 Bad Request`: el valor es menor a 1.<br/>`401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el `username` no coincide con el autenticado, o el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe la tarea.<br/>`409 Conflict`: la tarea no está activa o la ventana de votación está cerrada. |
| `GET /tasks/{taskId}/valuations` | Requiere JWT; exige ser miembro del grupo. | Devuelve el historial de la tarea: una entrada por cierre, con `timestamp` y `value`. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe la tarea. |
| `POST /groups/{groupId}/tasks` | Requiere JWT; exige ser miembro del grupo. | Crea la tarea. Acepta `initialValue` (por defecto `5`), que es la valoración inicial del creador. <br/>Responde `201`. | `400 Bad Request`: los campos no son válidos.<br/>`401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe la categoría indicada. |
| `GET /groups/{groupId}/tasks` | Requiere JWT; exige ser miembro del grupo. | Lista las tareas del grupo con `averageValuation`, el promedio de las valoraciones vigentes. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido.<br/>`403 Forbidden`: el usuario no pertenece al grupo.<br/>`404 Not Found`: no existe el grupo. |

## Exposición al frontend

- `TaskItem.tsx` agrega el botón "Value task", que sólo aparece si la actividad está `ACTIVE` y hay un usuario autenticado. Abre un `<dialog>` con un campo numérico (mínimo 1) que envía el `PUT` con el username del usuario actual. Al éxito, cierra el diálogo e invalida la query de tareas del grupo para refrescar el promedio.
- `TaskValuationGraph.tsx` dibuja el histórico con SVG propio, sin librería externa: ordena los puntos por timestamp, descarta los instantes inválidos, incluye siempre el cero en el eje Y para que las alturas sean comparables y rotula como máximo cuatro instantes en el eje X.
- `TaskCreateScreen.tsx` agrega el campo `initialValue`, con default `5`, que se envía al crear la actividad.
- `TaskDetailsScreen.tsx` monta `<TaskValuationGraph taskId={...} />` debajo del detalle de la actividad.

## Decisiones de diseño

### 1. Una valoración por persona y tarea

- **Contexto:** varias personas pueden valuar la misma tarea, y cada una puede cambiar de opinión.
- **Decisión:** `TaskValuation` tiene restricción única `(task_id, member_id)`, y `Task.setValuation` hace las dos operaciones: actualiza el voto existente o inserta uno nuevo.
- **Alternativas consideradas:**
    - Guardar cada voto como un registro aparte: el promedio contaría votos repetidos de la misma persona, y no se podría saber cuál es el voto vigente.
    - Guardar la valoración directamente en la tarea: no se podría representar a más de un votante sin una tabla propia.
- **Motivo de la decisión:** la clave natural garantiza un voto por persona, y el método único en la entidad evita que el servicio tenga que decidir entre insertar y actualizar.

### 2. La tarea nace valuada por su creador

- **Contexto:** el promedio de una tarea sin votos no está definido, y hasta que alguien vota no hay valor que repartir ni mostrar.
- **Decisión:** el constructor de `Task` registra la valoración inicial del creador, y `CreateTaskDTO.initialValue` la define con un valor por defecto de `5`.
- **Alternativas consideradas:**
    - Crear la tarea sin valoraciones: el promedio quedaría indefinido hasta la primera votación, y el reparto de puntos no podría calcularse.
    - Dejar que el primer votante determine el valor inicial: el valor de una tarea recién creada dependería de quién llegara primero.
- **Motivo de la decisión:** la tarea siempre tiene un valor desde su creación, y el creador puede corregirlo votando de nuevo.

### 3. El valor de la tarea es el promedio de las valoraciones

- **Contexto:** con varios votos surge la pregunta de cómo se resume la valoración de la tarea.
- **Decisión:** `getAverageValuation()` divide la suma de los puntajes por la cantidad de votos, con división entera.
- **Alternativas consideradas:**
    - Tomar la última valoración: dependería del orden de las acciones y descartaría el resto de los votos.
    - Usar el máximo o el mínimo: cualquiera de los dos penaliza al grupo según un extremo.
- **Motivo de la decisión:** el promedio resumen en un solo número la decisión colectiva del grupo, y es el valor que luego se reparte entre los participantes.

### 4. La votación se cierra en los últimos cinco minutos de cada hora

- **Contexto:** el histórico necesita un instante de corte claro, y la valoración debe ser estable mientras el grupo la consulta.
- **Decisión:** `createOrUpdateTaskValuation` rechaza la operación cuando el minuto es 55 o superior, y el planificador congela el promedio al minuto 50.
- **Alternativas consideradas:**
    - Cerrar la votación al llegar la fecha límite de la tarea: la ventana de votación dependería de cada tarea y el planificador no tendría un momento único de corte.
    - No cerrar nunca y calcular el promedio en el momento de leerlo: el valor de la tarea cambiaría continuamente y no habría un promedio estable que repartir.
- **Motivo de la decisión:** una ventana horaria común para todas las tareas permite un cierre único, ordenado y comparable entre tareas.

### 5. El cierre es una tarea programada que congela el promedio

- **Contexto:** el promedio de una tarea cambia con cada voto, así que hay que guardar una foto del valor en momentos concretos.
- **Decisión:** `saveTaskValuationsAtClose` corre con `@Scheduled(cron = "50 * * * * *")`, toma todas las tareas `ACTIVE` y guarda una `HistoricalTaskValuation` por cada una.
- **Alternativas consideradas:**
    - Calcular el histórico bajo demanda al consultar: el resultado dependería del momento de la consulta y no se podría reconstruir lo que se vio en el pasado.
    - Guardar el histórico al cambiar cada voto: se acumularían entradas por cada acción en lugar de una por cierre.
- **Motivo de la decisión:** el planificador produce un registro por periodo, con lo que el histórico es una serie de instantáneas comparable entre tareas.

### 6. El histórico es una entidad aparte de las valoraciones vigentes

- **Contexto:** los votos actuales se modifican, pero el histórico debe ser inmutable.
- **Decisión:** `HistoricalTaskValuation` es una tabla independiente, con clave natural `(task_id, closing_time)` y su propio repositorio. La columna que guarda el valor se llama `task_value` porque `value` es una palabra reservada en algunas bases, como H2.
- **Alternativas consideradas:**
    - Reusar `TaskValuation` con una marca de histórico: se mezclaría el estado mutable con el archivo de instantáneas y el modelo quedaría menos claro.
    - Guardar el histórico como un JSON en la tarea: no se podrían consultar las series de forma simple ni garantizar la integridad.
- **Motivo de la decisión:** separar ambas cosas deja el voto vigente como estado mutable y el histórico como un registro que sólo crece.

### 7. El username viaja en la ruta y debe coincidir con el usuario autenticado

- **Contexto:** la valoración es siempre la de quien la envía.
- **Decisión:** el endpoint es `PUT /tasks/{taskId}/valuations/{username}` y el controlador compara ese `username` con el del JWT antes de delegar; si no coinciden, lanza `MissingPermissionsException`.
- **Alternativas consideradas:**
    - No pedir el username en la ruta y usar sólo el usuario autenticado: la ruta quedaría ambigua sobre a quién corresponde la valoración.
    - Confiar en el username sin compararlo: la API podría atribuir un voto a otra persona.
- **Motivo de la decisión:** la ruta declara de quién es la valoración y la comparación impide que un cliente atribuya su voto a otro integrante.

### 8. El gráfico del histórico se dibuja con SVG propio

- **Contexto:** la pantalla de detalle tiene que mostrar cómo evolucionó el valor de la tarea.
- **Decisión:** `TaskValuationGraph` dibuja el gráfico con elementos SVG de React, sin incorporar librerías de gráficos.
- **Alternativas consideradas:**
    - Usar una librería de gráficos: agrega dependencias y estilos que hay que controlar para integrarla con el resto de la interfaz.
    - Mostrar sólo una tabla de valores: cumple con mostrar el histórico, pero pierde la lectura de tendencia que justifica el gráfico.
- **Motivo de la decisión:** el gráfico es un elemento acotado y el proyecto ya define sus propios estilos con CSS modules, así que el SVG propio evita una dependencia extra.
