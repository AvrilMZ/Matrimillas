
### Estado de tareas bajo revision
Se emplea en GroupMember la referencia de undew review (bajo revisión) para determinada persona y se va actualizando si es que tiene 3 submissions de estado rechazadas continuas en el lapso de 5d desde el primer rechazo, se deshace en caso de recibir 2 submissiones próximas aprobadas y reinicia el contador si no llega a 3 seguidas porque hay una aprobada de por medio e ignora las rechazadas con anterioridad.

### Revisores de la tarea nativamente
Al crear una tarea tiene 3 opciones: `NO_APPROVAL_NEEDED`, `ONE_REVIEWER_APPROVED`,`ALL_REVIEWERS_APPROVED`, ahora bien debe tener en cuenta que por más capacidad límite de reviewers se pida, si está en revisión debe acreditarse correctamente las 2 aprobaciones adicionales de ser necesario a la submission.


| Ubicación    | Archivos                                               | Propósito                                                                                                                                                                                                          |
| ------------ | ------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| backend/...  | GroupMember.java                                       | Arma la el entorno de "bajo revisión" en caso de cumplirse las condiciones necesarias                                                                                                                              |
| backend/...  | TaskSubmission.java                                    | Comprueba que de estar "bajo revisión" debe tener 2 aprobaciones o más                                                                                                                                             |
| backend/...  | TaskReviewService.java                                 | En las reviews contabiliza los rechazos para ser sumados a un miembro del grupo                                                                                                                                    |
| backend/...  | TaskReviewService.java                                 | Estable el estado en caso de cumplirse los 3 rechazos seguidos y maneja el caso de salir del estado por 2 aprobaciones seguidas                                                                                    |
| backend/...  | ApprovalMethod.java                                    | Utiliza requiredApprovals para establecer la cantidad pedida por tipo de método de forma abstracta para adaptarla a la cantidad de reviewers posteriormente.                                                       |
| backend/...  | GroupMemberDTO.java                                    | Actualizada con los campos underReview y approvalMissingToExitReview (adicionales)                                                                                                                                 |
| backend/...  | TaskSubmissionDTO.java                                 | Actualizada con los campos isSubmitterUnderReview(), getCurrentApprovals() y getRequiredApprovals().                                                                                                               |
| frontend/... | GroupMemberDTO.zod.ts y TaskSubmissionDTO.zod.ts       | Actualizan la información de GroupMemberDTO.java y TaskSubmissionDTO.java vía Orval.                                                                                                                               |
| frontend/... | El resto de archivos implementan la UI correspondiente | Reflejar visor frontal en la sección Task del estado de "bajo revisión" con la cantidad de submissiones restantes por aprobar y en el interior de la submission la cantidad necesaria de reviewers para aprobarla. |

### Decisiones de diseño

##### 1. Manejo del estado de bajo revisión

* **Contexto:** se necesita emplear una estructura que facilite un estado de manejo para las submissions con el usuario de "under review" ante rechazos reiterados.
* **Decisión:** se usa una funcionalidad bool junto con otra tipo Instance para manejar el instante desde que se empieza a tener las 3 penalizaciones, de caso contrario no se tiene y el bool lo contempla, junto a funcionalidades de contador de forma continua, sino puede resetearse ante aprobaciones de por medio.
* **Alternativas consideradas:** manejarlo desde TaskSubmissionState con UNDER_REVIEW, pero esto no cumpliría con los estándares pedidos en los criterios y porque enfrente más al lado del usuario que en la submission misma netamente.
* **Motivo de la decisión:** respeta al pie los criterios de aceptación y usa la lógica central de que un usuario es el que está "en revisión", eso no cambia el estado de la submission, pero sí tiene en cuenta la estructura del GroupMember para con el usuario correctamente según los rechazos reiterados.

##### 2. Asignaciones de reviewers 

* **Contexto:** se necesita usar para la doble aprobación por penalización 2 reviewers, pero se presenta la submission por un reviewer y solo resta un admin + un miembro
* **Decisión:** se decide usar según el tipo de método de aprobación una regla de aprobación mínima de acuerdo al contexto, por estado "bajo revisión", toma aquellos que puedan ejercer la revisión, ya sea un owner o reviewer de forma mínima.
* **Alternativas consideradas:** manejarlo como una especie de bypass momentáneo y también en otro caso no efectuar o dar por cancelada la submission instantáneamente.
* **Motivo de la decisión:** respeta sin duda los criterios y aún más prioriza la regla de negocio establecida para no desaparecerla y manejarla ante un/unos casos borde que no la hagan desaparecer, sino adaptarla al contexto requerido.