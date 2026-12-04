# Múltiples evidencias por entrega

Una tarea puede aceptar varios tipos de evidencia y una entrega puede incluir varios archivos. Antes había un solo tipo y un solo archivo. Ahora `Task.evidenceTypes` es un conjunto y `evidenceRequired` define si la evidencia es obligatoria; cada entrega guarda sus archivos en `TaskSubmissionEvidence`. En las apelaciones se copian las evidencias originales y se pueden agregar nuevas. La validación de extensiones queda en el backend; el `accept` del frontend es solo una ayuda.

## API

| Endpoint | Comportamiento |
| --- | --- |
| `POST /groups/{groupId}/tasks` | Recibe `evidenceTypes` y `evidenceRequired`. |
| `PUT /groups/{groupId}/tasks/{taskId}` | Mismos campos; si no hay tipos, `evidenceRequired` se normaliza a `false`. |
| `POST /tasks/{taskId}/submissions` | Multipart con `comment` y `files`. |
| `POST /submissions/{submissionId}/appeal` | Multipart con `comment` y `files` opcionales. |
| `GET /tasks/{taskId}/submissions` | Devuelve `evidences[]` con tipo y URL de almacenamiento. |

## Reglas de evidencia

| Configuración | Resultado |
| --- | --- |
| Sin tipos | La entrega no requiere archivos. |
| Con tipos y `evidenceRequired=false` | Se aceptan cero o más archivos; si se envían, la extensión debe ser válida. |
| Con tipos y `evidenceRequired=true` | Se exige al menos un archivo. |
| Archivo con extensión no permitida | Se rechaza con `400 Bad Request` y no se guarda la entrega. |
| Varios tipos permitidos | Se acepta el archivo si su extensión corresponde a al menos uno. |

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/task/` | `Task.java` | `Set<EvidenceType> evidenceTypes` y `boolean evidenceRequired`. |
| `model/task/submission/` | `TaskSubmission.java`, `TaskSubmissionEvidence.java` | Relación 1-N entre entrega y evidencias. |
| `schemas/task/` | `TaskCreateDTO`, `TaskUpdateDTO`, `TaskDTO`, `TaskSubmissionDTO`, `TaskSubmissionEvidenceDTO`, `EvidenceType` | Contrato de tipos y evidencias; `TaskSubmissionDTO` arma `evidences[]`. |
| `services/` | `TaskEvidenceService.java` | Valida y guarda archivos; detecta el tipo por extensión. |
| `services/` | `TaskSubmissionService.java`, `TaskAppealService.java` | Crean entregas con archivos y copian evidencias originales en apelaciones. |
| `services/repositories/` | `TaskSubmissionRepository.java` | Persistencia de entregas con cascada a `TaskSubmissionEvidence`. |
| `frontend/src/components/` | `TaskSubmissionForm.tsx`, `TaskSubmitAppealForm.tsx`, `TaskSubmissions/SubmissionCard.tsx` | Selección múltiple, `accept` según los tipos permitidos y visualización de archivos. |
| `frontend/src/screens/` | `TaskCreateScreen.tsx`, `TaskSubmitScreen.tsx`, `TaskSubmitAppealScreen.tsx` | Configuración de evidencias y envío de entregas o apelaciones. |

## Historia

Como creador de una tarea, quiero elegir qué tipos de evidencia acepta (ninguno, uno o varios) y si es obligatoria, para adaptar el control a cada tarea: exigir prueba en las importantes y dejar las chicas bajo sistema de honor.

## Criterios de aceptación

| Criterio de aceptación | Implementación |
| --- | --- |
| Dado que estoy creando o editando una tarea, cuando elijo los tipos de evidencia, entonces puedo marcar cualquier combinación de foto, video, etc, o ninguno. | `TaskCreateScreen` permite seleccionar varios tipos o ninguno; el backend los guarda en `task_evidence_types`. |
| Dado que la tarea no acepta ningún tipo de evidencia, cuando un integrante la entrega, entonces puede enviarla sin adjuntos y sigue el circuito de aprobación configurado. | `TaskSubmissionForm` no exige archivos y `TaskSubmissionService` acepta la entrega sin evidencias. |
| Dado que la tarea acepta varios tipos y la evidencia es obligatoria, cuando un integrante la entrega, entonces debe adjuntar al menos una evidencia de alguno de los tipos aceptados. | El formulario exige archivos y el backend rechaza una entrega sin evidencia cuando `evidenceRequired=true`. |
| Dado que la evidencia es opcional, cuando un integrante entrega sin adjuntos, entonces el sistema acepta la entrega. | El formulario y el backend aceptan entregas sin adjuntos cuando `evidenceRequired=false`. |
| Dado que la tarea acepta varios tipos, cuando un integrante adjunta varias evidencias en la misma entrega (por ejemplo, foto), entonces el Reviewer ve todas al revisarla. | `TaskSubmissionEvidence` guarda N archivos y `SubmissionCard` muestra todas las evidencias. |
| Dado que existen tareas creadas con un solo tipo de evidencia, cuando se despliega el cambio, entonces esas tareas conservan su tipo y su comportamiento no cambia. | Se mantienen `getEvidenceType()`/`setEvidenceType()`; las tareas viejas conservan un tipo y quedan obligatorias como antes. |

## Patrones utilizados

| Patrón | Dónde | Uso |
| --- | --- | --- |
| **Strategy** | `EvidenceValidator` + `EvidenceType` | Cada tipo de evidencia encapsula las extensiones que acepta. |
| **Mapper** | `TaskSubmissionDTO.fromEntity`, `TaskSubmissionEvidenceDTO.fromEntity` | Separa las entidades del contrato de la API. |

## Decisiones de diseño

### 1. Usar un `Set` y una tabla de relación

- **Contexto:** una tarea puede aceptar más de un tipo de evidencia.
- **Decisión:** modelar `evidenceTypes` como `Set<EvidenceType>` con una tabla de relación.
- **Motivo:** evitar duplicados y permitir consultas y validaciones simples.

### 2. Separar `evidenceRequired` de los tipos

- **Contexto:** aceptar un tipo no implica que la evidencia sea obligatoria.
- **Decisión:** guardar `evidenceRequired` como un booleano independiente.
- **Motivo:** representar las combinaciones posibles sin ambigüedad.

### 3. Guardar cada archivo como una entidad

- **Contexto:** una entrega puede tener varios archivos con metadatos propios.
- **Decisión:** crear `TaskSubmissionEvidence` con tipo y URL de almacenamiento.
- **Motivo:** conservar la información de cada archivo y mantener la relación con la entrega.

### 4. Validar extensiones en el backend

- **Contexto:** el atributo `accept` del navegador se puede eludir.
- **Decisión:** validar la extensión contra los tipos permitidos antes de guardar.
- **Motivo:** garantizar que solo se almacenen archivos válidos, sin importar el cliente.

### 5. Copiar evidencias al apelar

- **Contexto:** la apelación debe conservar la evidencia original y permitir agregar nueva.
- **Decisión:** copiar las filas de `TaskSubmissionEvidence` y asociar los archivos nuevos.
- **Motivo:** mantener el historial completo y que la revisión de la apelación vea todo el material.

La cobertura backend se apoya en `TaskServiceTest` y `TaskRestControllerTest`. La verificación de la interfaz fue manual.
