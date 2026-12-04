# Refactor de TaskServiceImpl

`TaskServiceImpl` concentraba creación, edición, participación, entregas, apelaciones, revisiones, valuaciones, bonus y armado de DTOs. El alcance de la historia era achicar esa clase porque violaba SRP de forma evidente. Se dividió en servicios por caso de uso y quedó como una fachada delgada que aplica el patrón **Facade** y delega en ellos. El contrato `TaskService` y los endpoints no cambiaron.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `services/` | `TaskServiceImpl.java` | Implementa el patrón **Facade** como fachada delgada, delega en los servicios y no tiene `@Transactional` de clase. |
| `services/` | `TaskManagementService.java`, `TaskParticipationService.java`, `TaskSubmissionService.java`, `TaskAppealService.java` | Casos de uso de gestión, participación, entregas y apelaciones. |
| `services/` | `TaskReviewService.java`, `TaskValuationService.java` | Revisiones y valuaciones. |
| `services/` | `TaskBonusService.java`, `TaskEvidenceService.java`, `TaskPointsService.java`, `TaskDtoAssembler.java` | Auxiliares de bonus, evidencias, movimientos de puntos y armado de DTOs. |
| `services/repositories/` | Repositorios de tareas, entregas, evidencias, reviews y movimientos | Persistencia usada por los servicios. |

## Alcance

Achicar `TaskServiceImpl` porque concentraba demasiadas responsabilidades y violaba SRP. La clase quedó como una **Facade** delgada y la lógica se repartió en servicios por caso de uso.

## Patrones utilizados

| Patrón | Dónde | Uso |
| --- | --- | --- |
| **Facade** | `TaskServiceImpl` | Expone una interfaz única (`TaskService`) y delega en los servicios de cada caso de uso. |
| **Service Layer** | `TaskManagementService`, `TaskParticipationService`, `TaskSubmissionService`, `TaskAppealService`, `TaskReviewService`, `TaskValuationService` | Encapsula la lógica de negocio y los límites transaccionales. |
| **Mapper** | `TaskDtoAssembler`, `TaskMapper` | Convierte entidades de dominio al contrato de salida sin mezclar ese armado con la lógica de negocio. |

## Decisiones de diseño

### 1. Mantener `TaskService` como contrato

- **Contexto:** el controller y las pruebas existentes dependen de `TaskService`.
- **Decisión:** conservar la interfaz y hacer que `TaskServiceImpl` actúe como **Facade**, delegando en los servicios.
- **Motivo:** evitar cambios en la API interna y reducir el riesgo del refactor.

### 2. Separar por caso de uso, no por entidad

- **Contexto:** una operación de tareas involucra tareas, entregas, reviews, puntos y miembros.
- **Decisión:** agrupar la lógica en servicios de gestión, participación, entrega, apelación, revisión y valuación.
- **Motivo:** cada servicio tiene una responsabilidad concreta y se puede entender y probar por separado.

### 3. Transacciones en los servicios de caso de uso

- **Contexto:** una transacción a nivel de clase abarcaba operaciones que no siempre debían compartir el mismo límite.
- **Decisión:** declarar `@Transactional` en los métodos que modifican datos.
- **Motivo:** delimitar mejor cada operación y evitar transacciones más largas de lo necesario.

### 4. Conservar `TaskServiceTest` como regresión

- **Contexto:** el test existente cubre el comportamiento de la **Facade** y de los flujos principales.
- **Decisión:** no dividirlo en suites por servicio ni agregar pruebas nuevas en este refactor.
- **Motivo:** preservar la cobertura funcional y detectar regresiones sin duplicar escenarios.

### 5. Centralizar el armado de DTOs

- **Contexto:** la construcción de respuestas estaba mezclada con la lógica de negocio.
- **Decisión:** mover el armado a `TaskDtoAssembler` y a un mapper estático de tareas.
- **Motivo:** evitar diferencias entre endpoints y reducir la duplicación.

El frontend no requirió cambios. La suite backend existente se mantiene como verificación del refactor.
