#### 1. Manejar TaskService con las validaciones de actividad de la bonificación
Ahora bien inicialmente se había manejado de forma sencilla la estructura de bonificaciones, ahora bien se abstrajo más e incorpora correctamente el hecho de manejar únicamente la actividad de las bonificaciones que tengan el estado activo, dado que antes se contabilizaban todas al hacer solo un borrado "lógico" de la UI sin contabilizar la flag del bonus rule.

#### 2. Incorporar en la UI validaciones con un cambio desde el backend
Se incorpora correctamente validaciones por métodos usados en el backend como wouldApplyTo y appliesToTask, la segunda entiende que debe actuar para los casos en que podría efectivamente contribuir al contador para el bonus, mientras que would aplica de forma directa en la necesidad de al cumplir o bien ser submitter de x task, aplica el bonus de forma directa con las validaciones internas que conlleva determinado tipo de bonus que ya conlleva de por sí su respectivo dto.

| Ubicación                              | Archivos                                       | Propósito                                                                                                                                                                                   |
| -------------------------------------- | ---------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `model/task/`                          | `TaskMapper.java`                              | Se agrega al mapeador del dto de TaskDTO el TaskBonusPreviewDTO para incluír bonusPreview y facilitar la tarea en la UI.                                                                    |
| `schemas/task/`                        | `TaskDTO.java`, `TaskBonusPreviewDTO.java`     | Agrega el campo de preview en caso de tener que informar por un bonus a acreditarse para la UI.<br>Además incorpora el dto de preview del bonus en la task con su estado y características. |
| `services/`                            | `TaskSericeImpl.java`                          | Incorpora validaciones por bonificaciones en casos activos de tales reglas si están en vigor de funcionamiento y sino, no se las tiene en cuenta.                                           |
| `src/tests/`                           | `TaskRestControllerTest.java`                  | Validar adicionalmente con bonificaciones.                                                                                                                                                  |
| `frontend/src/api/schemas/`            | `TaskDTO.zod.ts`, `TaskBonusPreviewDTO.zod.ts` | Incorpora al front el campo de validación por preview de una bonus rule.<br>Además el DTO neto de taskbonus con sus características de validación propuestas del backend.                   |
| `frontend/src/components/TaskCatalog/` | `TaskCatalog.tsx`                              | Incorpora de forma base la preview para las bonificaciones en el catálogo.                                                                                                                  |
| `frontend/src/components/TaskDetails/` | `TaskDetails.tsx`                              | Detalla de forma correcta en los detalles de dicha tarea los campos de base value, final value con bonus y el bonus neto proporcionado.                                                     |
| `frontend/src/components/TaskList/`    | `TaskItem.tsx`                                 | Muestra en el listado de tarea una notación visual de si puede sumar para bonus actuales para el usuario actual del grupo donde se encuentra.                                               |
| `frontend/src/components/TaskDetails/` | `TaskDetails.test.tsx`                         | Validación del front con VITEST de los detalles de una/s bonificaciones activas.                                                                                                            |

### Decisiones de diseño

##### 1.  Abstraer comportamiento de creación y de aplicación

- **Contexto:** ante un caso de creación de una bonus rule se tienen que tener determinados campos y en la aplicación, otros menos, de forma adicional son funcionalidades distintas que necesitan diferentes campos uno de otros, pero tienen ciertos en común de una clase padre abstracta.
- **Decisión:** se decide abstrar con el patrón Visitor dispatch que permite mapear de forma correcta a varios visitantes como lo son para el caso de creación y aplicación diferentes tipo de DTOs para todos los eventos de bonus rules (varios) y aplicar de forma efectiva la funcionalidad específica a tiempo de ejecución.
- **Alternativas consideradas:** antes estaba definido sencillamente como un **Strategy**, pero de esta forma se puede acoplar de forma más ágil la lógica del dominio.
- **Motivo de la decisión:**  se considera que podía mantener una estructura y lógica separa de mejor forma porque la creación y aplicación prácticamente no tenían mucha diferencia y se la tomaba de un DTO exclusivo para la bonus rule particular, pero sin diferenciar en el proceso a la funcionalidad a usar.

##### 2. Separación de responsabilidad individual (SRP) en aplicación de bonificaciones

- **Contexto:** se evaluaba con anterioridad una funcionalidad de llamada "meetConditionForBonus" que manejaba las validaciones correspondientes para aplicar un bonus a cierta clase y para llevar la lógica de la task ante la necesidad de aportar al contador en la bonus rule del usuario en el grupo.
- **Decisión:** se decide separar las 2 responsabilidades de combos y de task en 2 funcionalidades divididas como lo son **appliesToTask** para manejar el hecho de que la submission de x task cumpla el requerimiento totalmente necesario de la bonus rule x y **wouldApplyTo** para confirmar de que no haber pasado el check in de **appliesToTask**, entonces seguro que no se va a aplicar ningún bonus de actualización para la tarea completada, por tanto **meetConditionForBonus** se limita a derivar en dicho funcionalidades que permitan validar condiciones de aplicación de dicho bonus.
- **Alternativas consideradas:** inicialmente maneja múltiples lógicas del dominio una sola función.
- **Motivo de la decisión:** entender y organizar de mejor forma la lógica interna del manejo de un combo y sus condiciones de aplicación para el usuario de determinado grupo de forma mucho más amena.

