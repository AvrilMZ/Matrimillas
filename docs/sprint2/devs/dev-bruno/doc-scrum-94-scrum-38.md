# Registro de decisiones de diseño

Cubre: **SCRUM-94** (MR !30) y **SCRUM-38** (MR !38)

Formato de cada registro: **Contexto → Decisión → Alternativas descartadas → Consecuencias**.

| ID | Decisión | Ticket | Estado |
|----|----------|--------|--------|
| ADR-01 | El permiso de administración sale del rol `ADMIN`, no de ser el creador | SCRUM-94 | Aceptada |
| ADR-02 | Modelo de roles `ADMIN` / `REVIEWER` / `MEMBER` con un único `ADMIN` | SCRUM-94 | Aceptada |
| ADR-03 | Autorización se valida en `GroupService` (`requireMember/Admin/Reviewer`) | SCRUM-94 | Aceptada |
| ADR-04 | Endpoint dedicado para cambiar el rol de un integrante | SCRUM-94 | Aceptada |
| ADR-05 | Pertenencia al grupo obligatoria para leer grupos, miembros y actividades | SCRUM-94 | Aceptada |
| ADR-06 | Migración de datos de `group_members.role` pendiente | SCRUM-94 | Aceptada |
| ADR-07 | Frontend de gestión de miembros: UI refleja permisos, backend manda | SCRUM-94 | Aceptada |
| ADR-08 | Método de aprobación por tarea configurable desde el frontend | SCRUM-38 | Aceptada |
| ADR-09 | Reglas de visibilidad del botón de revisión en la UI | SCRUM-38 | Aceptada |
| ADR-10 | Categoría por defecto al crear un grupo (reemplaza el seed de tareas) | SCRUM-38 | Aceptada |
| ADR-11 | Tema claro/oscuro con tokens CSS y rediseño general | SCRUM-38 | Aceptada |
| ADR-12 | Patrón Strategy para el método de aprobación | SCRUM-38 | Aceptada |
| ADR-13 | Jerarquía polimórfica de `Evidence` creada con una Factory | Adicional | Aceptada |

---

# SCRUM-94 — Asignación y administración de roles de grupo

## ADR-01 — El permiso de administración sale del rol `ADMIN`, no de ser el creador

**Contexto**

La historia de usuario habla de un *Owner* con permisos exclusivos. En la primera versión, "Owner" era quien había creado el grupo (`Group.usernameCreator`) y los permisos se validaban contra ese campo. Eso ataba el permiso a un dato histórico y no permitía expresar jerarquías (reviewer, member) de forma uniforme.

**Decisión**

Se deja de validar permisos con `usernameCreator`. Al crear un grupo, el creador recibe automáticamente el rol `ADMIN` en `GroupMember`, y **todos los permisos se resuelven mirando `GroupMember.role`**. Para el código, "Owner" de la historia de usuario equivale a `ADMIN`.
`Group.usernameCreator` se conserva como dato histórico (y por posibles usos futuros), pero ya no interviene en ninguna validación.

**Alternativas descartadas**

- *Seguir validando con `usernameCreator`:* dos fuentes de verdad (creador y rol) y no escala a más roles.
- *Aceptar "creador OR admin":* ambigüedad sobre cuál manda y más casos de borde en los tests.
- *Eliminar `usernameCreator`:* implica migración y se pierde información histórica sin beneficio inmediato.

**Consecuencias**

- Un único criterio de autorización, testeable con `GroupRole`.
- La función de "quien creó el grupo" sigue vigente a nivel de datos, pero ya no otorga privilegios por sí misma.
- El creador del grupo es siempre el `ADMIN` inicial (ver ADR-02 sobre por qué ese rol no se transfiere).

---

## ADR-02 — Modelo de roles `ADMIN` / `REVIEWER` / `MEMBER` con un único `ADMIN`

**Contexto**

Los criterios de aceptación piden poder asignar el rol *Reviewer* y que un *Member* no pueda administrar ni cambiar roles. Además, la revisión de evidencias (SCRUM-38 y siguientes) necesita saber quién puede aprobar o rechazar.

**Decisión**

- Se agrega `REVIEWER` al enum `GroupRole`.
- Las capacidades viven en el propio enum:
  - `canManageGroup()` → solo `ADMIN`.
  - `canReview()` → `ADMIN` y `REVIEWER`.
  - `MEMBER` no administra ni revisa.
- Cada grupo tiene **un único `ADMIN`**: no se puede asignar `ADMIN` a otro integrante ni modificar al `ADMIN` actual.
- La lógica de revisión de evidencias **no** se implementa en este MR; solo queda la base de permisos.

**Alternativas descartadas**
- *Múltiples admins:* simplifica la gestión de roles pero diluye la responsabilidad y complica reglas como "no modificar al admin".
- *Permisos granulares (tabla de permisos por usuario):* más flexible, pero sobredimensionado para tres roles fijos.
- *Flags booleanos en `GroupMember` (`isReviewer`, etc.):* permite combinaciones inválidas y duplica la información que ya da el rol.

**Consecuencias**

- Agregar un permiso nuevo implica tocar un solo lugar (el enum).
- Sin transferencia de `ADMIN`, si el admin abandona el grupo hoy no hay un mecanismo de sucesión (queda como limitación conocida).

---

## ADR-03 — Autorización se valida en `GroupService`

**Contexto**

Las validaciones de pertenencia/permisos estaban repartidas y duplicadas (por ejemplo, la invitación revisaba admin con lógica propia y lanzaba `AccessDeniedException`).

**Decisión**

Se centralizan en tres métodos de `GroupService` que devuelven el `GroupMember` validado:
- `requireMember(groupId, username)`
- `requireAdmin(groupId, username)`
- `requireReviewer(groupId, username)`

Los errores se modelan con excepciones de dominio que el manejador global traduce a HTTP:

| Excepción | HTTP |
|-----------|-----:|
| `InsufficientGroupPermissionsException` (extiende `MissingPermissionsException`) | 403 |
| `MemberNotFoundException` / `GroupNotFoundException` | 404 |
| `AdminRoleConflictException` (extiende `ConflictException`) | 409 |

`POST /groups/{groupId}/invitations` pasa a usar `requireAdmin` (mismo comportamiento, ahora basado en rol).

**Alternativas descartadas**

- *Anotaciones de seguridad (`@PreAuthorize`) con expresiones por grupo:* el rol depende de la membresía en un grupo concreto, no de la sesión, así que habría que resolver igual la membresía a mano.
- *Validar en cada controller:* duplicación y riesgo de olvidar una validación.

**Consecuencias**

- Los tests unitarios cubren cada `require*` de forma aislada.
- Las reglas quedan en la capa de servicio, no en la de transporte.

---

## ADR-04 — Endpoint dedicado para cambiar el rol de un integrante

**Contexto**

Hace falta que el `ADMIN` asigne y modifique roles de otros integrantes, con respuestas claras ante cada tipo de rechazo (criterio de aceptación: "rechaza la acción y muestra permisos insuficientes").

**Decisión**

`PUT /groups/{groupId}/members/{username}/role` con body `{ "role": "REVIEWER" | "MEMBER" }`.

Reglas (en este orden):
1. El grupo debe existir (404).
2. El solicitante debe ser `ADMIN` (403; esto cubre `MEMBER` y `REVIEWER`).
3. El integrante objetivo debe pertenecer al grupo (404).
4. No se puede modificar al `ADMIN` actual (409).
5. No se puede asignar `ADMIN` (409).
6. Body vacío, rol nulo o inválido (400, vía `@NotNull` en `UpdateMemberRoleDTO`).

Si falla cualquier validación no se persiste nada.
Se permite `REVIEWER → MEMBER` y `MEMBER → REVIEWER`.

**Alternativas descartadas**

- *Reutilizar un endpoint genérico de actualización de miembro:* mezcla responsabilidades y dificulta documentar los errores.
- *Permitir asignar `ADMIN` con transferencia automática:* queda fuera de alcance (ver ADR-02).

**Consecuencias / a verificar**

- El `api-docs.json` incluido en el MR de SCRUM-38 describe esta operación como `PATCH /groups/{groupId}/members/{username}`, mientras que el controller del MR de SCRUM-94 usa `PUT .../{username}/role`. **Conviene confirmar cuál es la versión vigente** y regenerar el cliente OpenAPI/Orval si hay desfasaje.

---

## ADR-05 — Pertenencia al grupo obligatoria para leer grupos, miembros y actividades

**Contexto**

`GET /groups` listaba todos los grupos (incluso ajenos) y `GET /groups/{id}` / `GET /groups/{id}/members` eran accesibles sin ser miembro, exponiendo IDs y roles. Se vio en la demo del sprint 1. Además, una actividad podía crearse en otro grupo cambiando manualmente el `groupId`.

**Decisión**

- `GET /groups`: devuelve solo los grupos del usuario autenticado; el filtro por nombre se aplica sobre ese conjunto.
- `GET /groups/{id}` y `GET /groups/{id}/members`: requieren pertenencia. Grupo inexistente → 404; existente pero ajeno → 403.
- Actividades (`POST`, `GET`, `DELETE` bajo `/groups/{groupId}/activities`): validan pertenencia y que la actividad pertenezca al grupo de la URL.
- El creador de una actividad puede borrar la suya; el `ADMIN` puede borrar las de otros (ahora por rol).

**Alternativas descartadas**

- *Grupos visibles para todos (lectura abierta):* filtra información de grupos privados.
- *Devolver 404 también para grupos ajenos:* evita revelar que el grupo existe, pero se priorizó diferenciar 403/404 para que el frontend muestre mensajes claros.

**Consecuencias**

- Un usuario externo puede inferir que un `id` existe (403 vs 404). Es un trade-off aceptado por claridad de errores.
- Se cierra la vía de crear/borrar actividades en grupos ajenos manipulando la URL.

---

## ADR-06 — Migración de `group_members.role`

**Contexto**

Con el nuevo valor `REVIEWER`, las bases locales creadas antes del MR solo conocen `ADMIN` y `MEMBER`.

**Decisión (provisoria)**

Para el equipo: borrar `data/` de Docker y ejecutar `docker compose down` + `docker compose up -d` para regenerar la base.

**Alternativas**

- *Migrar la base con una herramienta de migraciones (p. ej. Flyway/Liquibase) o script SQL sobre `group_members.role`:* es lo correcto para conservar datos, pero **no se investigó todavía**.

**Consecuencias**

- Deuda técnica: antes de cualquier entorno con datos que importen (demo, producción) hace falta una estrategia de migración.

---

## ADR-07 — Frontend de gestión de miembros: la UI refleja permisos, el backend manda

**Contexto**

El `ADMIN` necesita ver y cambiar roles; el resto de los usuarios solo ver; y quien no pertenece al grupo no debe ver nada.

**Decisión**

- Se regenera el cliente OpenAPI/Orval y los schemas Zod; se agregan el cliente de cambio de rol y el de listado de miembros.
- Nueva pantalla `/groups/:id/members` (accesible desde la pantalla del grupo): muestra username y rol, identifica visualmente al `ADMIN`, y muestra selectores (`MEMBER` / `REVIEWER`) **solo al `ADMIN`**, sin permitir modificar al propio `ADMIN`.
- El selector se deshabilita mientras se actualiza; al éxito se invalida la lista; los errores del backend se muestran en pantalla.
- Pantalla del grupo: oculta acciones mientras carga, no muestra `New activity` ni `Group members` si el usuario no pertenece, y muestra mensajes para `403`/`404`.
- Estilos con **CSS Modules** por componente/pantalla, sin tocar estilos globales (para evitar conflictos con otros módulos).

**Alternativas descartadas**

- *Confiar solo en la UI para ocultar acciones:* inseguro; por eso todas las reglas se validan también en el backend (ADR-03/04/05).
- *Editar estilos globales:* riesgo de colisiones con trabajo en paralelo de otras ramas (esta restricción se relajó luego, ver ADR-11).

**Consecuencias**

- Si el backend cambia una regla, la UI puede mostrar una acción que el servidor rechaza; el mensaje de error del backend cubre ese caso.

---

# SCRUM-38 — Configuración del método de aprobación

## ADR-08 — Método de aprobación por tarea, configurable desde el frontend

**Contexto**

La historia pide definir, por actividad, el mecanismo de aprobación: auto-aprobación, un reviewer o todos los reviewers, para ajustar la rigurosidad según la tarea.

**Decisión**

- El método de aprobación es un atributo **de la tarea** (no del grupo), con tres valores:
  - `NO_APPROVAL_NEEDED` — sin revisión / auto-aprobación.
  - `ONE_REVIEWER_APPROVED` — alcanza con un reviewer.
  - `ALL_REVIEWERS_APPROVED` — deben aprobar todos los reviewers.
- Se elige al crear la tarea (`TaskCreateScreen`, como selector con etiquetas legibles: "No approval needed", "One reviewer", "All reviewers"), con valor por defecto `NO_APPROVAL_NEEDED`.
- El schema Zod valida el valor con un `enum` cerrado, alineado con el contrato OpenAPI.
- Detalle y listado de tareas muestran el método con etiquetas amigables en lugar del valor crudo del enum (con fallback al valor original si aparece uno desconocido).
- El método también es filtrable en el listado de tareas del grupo (`approvalMethod` como query param).

**Alternativas descartadas**

- *Método único a nivel grupo:* no cubre el criterio "según la naturaleza y complejidad de la tarea".
- *Reemplazar el enum por un campo numérico de "aprobaciones requeridas":* más flexible, pero fuera del contrato definido; `ALL_REVIEWERS` depende de cuántos reviewers tenga el grupo en cada momento.

**Consecuencias**

- La semántica de `ALL_REVIEWERS_APPROVED` depende del conjunto de reviewers vigente (ver ADR-02): si se agregan o quitan reviewers con entregas pendientes, el comportamiento debe definirse explícitamente.

---

## ADR-09 — Reglas de visibilidad del botón de revisión en la UI

**Contexto**

Los criterios indican que solo un `REVIEWER` o el `ADMIN` (Owner) pueden aprobar o rechazar una entrega.

**Decisión**

En `TaskSubmissionsScreen`, la UI permite revisar una entrega solo si se cumplen **las tres** condiciones:
1. El usuario actual es `ADMIN` o `REVIEWER` del grupo (misma regla que `GroupRole.canReview()`).
2. La entrega **no es del propio usuario** (no se auto-revisa).
3. La entrega está en estado `PENDING`.

El componente `SubmissionCard` recibe un booleano `canReview` y no conoce las reglas de roles.

**Alternativas descartadas**

- *Mostrar siempre el formulario y que el backend rechace:* peor experiencia y errores evitables.
- *Calcular los permisos dentro de cada card:* duplica lógica; se prefirió una única función en la pantalla.

**Consecuencias / a verificar**

- La regla "no revisar la propia entrega" se ve en el frontend; **confirmar que el backend también la impone**, porque ocultar un botón no es una garantía de seguridad.

---

## ADR-10 — Categoría por defecto al crear un grupo (reemplaza el seed de tareas)

**Contexto**

Al crear un grupo, el controller invocaba `taskService.seedTasksForGroup(...)` dentro de un `try/catch` que ignoraba errores. Mezclaba lógica de negocio en la capa de transporte, silenciaba fallos y creaba tareas de ejemplo que el usuario no pidió. Al mismo tiempo, para crear una tarea hace falta una categoría existente.

**Decisión**

- Se elimina el seed de tareas del `GroupRestController` (y su dependencia de `TaskService`).
- `GroupServiceImpl.createGroup` agrega una categoría por defecto **"Tareas del hogar"** antes de guardar el grupo, de modo que se pueden crear tareas desde el primer momento.
- La búsqueda de categoría al crear una tarea pasa a ser **case-insensitive** (`equalsIgnoreCase`).

**Alternativas descartadas**

- *Mantener el seed de tareas:* datos que el usuario no creó y manejo de errores que los silencia.
- *Sin categoría por defecto:* el usuario debe crear una categoría antes de poder crear su primera tarea.

**Consecuencias**

- Todo grupo nuevo arranca con 1 categoría; el test de integración se actualizó para esperar 2 (la por defecto + la creada en el test).
- Los grupos existentes no reciben la categoría retroactivamente.

---

## ADR-11 — Tema claro/oscuro con tokens CSS y rediseño general

**Contexto**

El MR !38 incluye una mejora visual de toda la aplicación y modo claro (el oscuro era el default).

**Decisión**

- Paleta definida como **tokens CSS** en `theme.css`: `[data-theme="dark"]` y `[data-theme="light"]`.
- `ThemeContext` setea `data-theme` en `<html>` y persiste la elección en `localStorage`; si no hay preferencia guardada se usa la del sistema (`prefers-color-scheme`), con oscuro como valor base.
- `ThemeToggle` (luna/sol) permite cambiar de tema; hay tests de `ThemeContext` (persistencia y lectura inicial).
- Estilos siguen en **CSS Modules** por componente, consumiendo los tokens.
- Se unifican layouts de autenticación y dashboard (`AuthLayout`, `DashboardShell`) y componentes de formulario.

**Alternativas descartadas**

- *Solo `prefers-color-scheme` sin toggle:* el usuario no puede elegir.
- *Librería de UI/tema externa:* nueva dependencia para algo resoluble con variables CSS.

**Consecuencias**

- Esto **flexibiliza la regla de SCRUM-94** de no tocar estilos globales: ahora hay una capa global (tokens) que los módulos consumen. Cualquier color nuevo debería salir de los tokens, no de valores fijos.
- Un MR que mezcla feature (SCRUM-38) y rediseño global es difícil de revisar, conviene separarlos en el futuro.

---

## ADR-12 — Patrón Strategy para el método de aprobación

**Contexto**

El método de aprobación de una tarea (ADR-08) cambia cuándo una entrega pasa a estar aprobada: con un reviewer alcanza una aprobación; con todos los reviewers deben aprobar todos los del grupo, y mientras falten decisiones la entrega sigue pendiente. Poner esa lógica con `if/switch` sobre el enum dentro del servicio de tareas la mezcla con el resto del flujo de revisión y obliga a tocarlo cada vez que aparece un método nuevo.

**Decisión**

Se aplica el patrón **Strategy** en `model/activity/strategy`:
- `ApprovalStrategy`: interfaz que define cómo se decide si una entrega queda aprobada.
- `OneReviewerApprovalStrategy`: aprueba cuando un reviewer (o el `ADMIN`) aprueba.
- `AllReviewersApprovalStrategy`: aprueba solo cuando todos los reviewers requeridos aprobaron; hasta entonces la entrega queda pendiente.
- `ApprovalStrategyFactory`: elige la estrategia según el `approvalMethod` de la tarea.

Hay estrategias para `ONE_REVIEWER_APPROVED` y `ALL_REVIEWERS_APPROVED`. No hay una clase para `NO_APPROVAL_NEEDED`: ese caso parece resolverse sin estrategia (la auto-aprobación ocurre al enviar la entrega, sin pasar por revisión). **Confirmar cómo lo maneja el factory o el servicio.**

**Alternativas descartadas** (reconstruidas, a validar con el equipo)

- *Lógica dentro del enum (método abstracto por valor):* es más compacto, pero mezcla reglas de negocio que dependen de repositorios y reviewers con un tipo pensado para ser un valor.

**Consecuencias**

- Agregar un método de aprobación nuevo implica una clase nueva y una entrada en el factory, sin tocar las demás estrategias (OCP).
- Cada estrategia se puede testear aislada de la base de datos y del flujo completo de revisión.
- La regla de `ALL_REVIEWERS_APPROVED` depende de quiénes son los reviewers en el momento de evaluar (ver consecuencias de ADR-08).

---

## ADR-13 — Jerarquía polimórfica de `Evidence` creada con una Factory

**Contexto**

Las tareas pueden requerir distintos tipos de evidencia al enviar una entrega. Tratarlos con un único objeto lleno de condicionales según el tipo vuelve frágil cualquier cambio. Esta parte fue un agregado adicional a lo pedido por los tickets.

**Decisión**

En `model/activity/evidence` se modela la evidencia como una jerarquía:
- `Evidence`: abstracción común.
- `ImageEvidence`, `AudioEvidence`, `FileEvidence`: una implementación por tipo.
- `EvidenceType`: enum que identifica el tipo.
- `EvidenceFactory`: crea la `Evidence` concreta a partir del `EvidenceType`.

Así el resto del código trabaja contra `Evidence` y solo la factory conoce las clases concretas.

**Alternativas descartadas** (reconstruidas, a validar con el equipo)

- *Una sola clase con un campo `type` y condicionales:* más corta, pero cada tipo nuevo agrega ramas en varios lugares.
- *Guardar solo la URL como texto sin modelar el tipo:* no permite validar ni tratar cada tipo de forma distinta.

**Consecuencias / a verificar**

- Un tipo de evidencia nuevo implica una clase y una entrada en la factory.
- En el `api-docs.json` del MR de SCRUM-38, `EvidenceType` aparece como `IMAGE`, `VIDEO`, `DOCUMENT`, `NONE`, mientras que las clases de la captura son imagen, audio y archivo. **Confirmar si el enum y el contrato OpenAPI se actualizaron** para que coincidan con la jerarquía.
- Indicar a qué ticket o MR corresponde, ya que no figura en SCRUM-94 ni SCRUM-38.

---

## Notas

Varias cosas fueron cambiadas con el SCRUM-100, el cual fue inesperado y de golpe, por lo que cosas como la clase `Evidence` fueron fusionadas con otra, y el factory tambien se perdio. El strategy fue cambiado a enums y me cambiaron varias cosas
