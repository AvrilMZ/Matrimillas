# Fecha local y zona horaria argentina

Las fechas de vencimiento son fechas locales sin hora. Antes se interpretaban y persistían con UTC, por lo que podían correrse un día. Ahora el contrato usa `LocalDate` y `YYYY-MM-DD`, la persistencia guarda un `Date` al final del día argentino y `ArgentinaTime` centraliza la zona `America/Argentina/Buenos_Aires`. Las reglas de bonus y el scheduler también usan esa zona. En el frontend se separó el formateo de fechas puras del formateo de timestamps para evitar conversiones UTC.

## API

| Endpoint | Comportamiento |
| --- | --- |
| `POST /groups/{groupId}/tasks` | `dueDate` es obligatorio y se recibe en `YYYY-MM-DD`. |
| `PUT /groups/{groupId}/tasks/{taskId}` | `dueDate` es opcional; si se envía, se interpreta igual que en la creación. |
| `GET /groups/{groupId}/tasks` | `dueDate` se devuelve sin hora; `dueDateFrom` y `dueDateTo` son inclusivos. |
| Respuestas `TaskDTO` | `dueDate` se serializa como `YYYY-MM-DD` en listados, creación y edición. |

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `common/time/` | `ArgentinaTime.java` | Zona argentina y helpers de fecha/hora. |
| `model/task/` | `Task.java`, `TaskMapper.java` | `LocalDate` en el modelo y conversión a `YYYY-MM-DD` en las respuestas. |
| `services/` | `TaskManagementService.java`, `TaskValuationService.java`, `TaskBonusService.java` | Parseo, persistencia con `dateAtEndOfDay`, reglas y valuaciones con zona argentina. |
| `model/bonus/rules/` | `BirthdayRule.java`, `WeekendRule.java` | Reglas evaluadas con fecha/hora argentina. |
| `frontend/src/config/` | `date.ts` | `todayInArgentina`, `parseLocalDate`, `formatDate`, `formatDateTime`, `daysUntil`, `hourInArgentina`, `addDaysToToday`. |
| `frontend/src/screens/` | `TaskCreateScreen.tsx`, `MainScreen.tsx` | Entrada y visualización de fechas de vencimiento. |
| `frontend/src/components/` | `InputFields.tsx`, `TaskList/TaskItem.tsx`, `TaskDetails/TaskDetails.tsx` | Entrada y visualización de fechas de vencimiento. |
| `frontend/src/components/` | `PointMovements.tsx`, `SubmissionCard.tsx`, `TaskValuationGraph.tsx`, `PointTransfers.tsx` | Formateo de timestamps con zona argentina. |

## Historia

Como usuario en Argentina, quiero que todos los horarios y los cortes de día, semana y mes se calculen en hora argentina, para que cooldowns, bonus por día, vencimientos y resúmenes caigan en el día que espero.

La implementación centraliza la zona en `ArgentinaTime`, usa fechas locales sin hora para `dueDate` y separa el formateo de fechas puras del de timestamps en el frontend.

## Patrones utilizados

| Patrón | Dónde | Uso |
| --- | --- | --- |
| **Mapper** | `TaskMapper` | Convierte `Task` a `TaskDTO` y expone `dueDate` como fecha local. |

## Decisiones de diseño

### 1. Usar `LocalDate` en el contrato

- **Contexto:** el vencimiento es una fecha de calendario, no un instante con hora.
- **Decisión:** recibir y devolver `dueDate` como `LocalDate`/`YYYY-MM-DD`.
- **Motivo:** eliminar las ambigüedades de zona horaria en la API.

### 2. Persistir al final del día argentino

- **Contexto:** la base existente usa `Date` y no se quería migrar la columna.
- **Decisión:** convertir `LocalDate` a `Date` con la hora final del día argentino.
- **Motivo:** mantener compatibilidad y hacer que la tarea siga vigente durante todo el día.

### 3. Centralizar la zona en `ArgentinaTime`

- **Contexto:** la zona estaba repetida en varios puntos y era fácil usar UTC por error.
- **Decisión:** concentrar la zona y los helpers en `ArgentinaTime`.
- **Motivo:** asegurar un único criterio para reglas, persistencia y cálculos.

### 4. Separar fecha pura de timestamp

- **Contexto:** `new Date("YYYY-MM-DD")` interpreta la fecha como UTC y puede mostrar el día anterior.
- **Decisión:** usar `parseLocalDate`/`formatDate` para fechas puras y `formatDateTime` para timestamps.
- **Motivo:** evitar corrimientos en la interfaz y mantener el mismo contrato que el backend.

### 5. Usar la zona argentina en reglas y scheduler

- **Contexto:** los bonus dependen del día y la hora local, y el scheduler debe ejecutarse en la misma zona.
- **Decisión:** evaluar reglas y programar tareas con `America/Argentina/Buenos_Aires`.
- **Motivo:** que los cortes de día y las ventanas horarias coincidan con la operación real.

La cobertura backend se apoya en `BirthdayRuleTest`, `WeekendRuleTest`, `TaskServiceTest` y `TaskRestControllerTest`. La verificación del frontend fue manual.
