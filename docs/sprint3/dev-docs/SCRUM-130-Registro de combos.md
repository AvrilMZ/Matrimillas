# Registro de combos semanales

> **SCRUM-130**
> **Responsable:** martinkupa

Un combo es una regla de bonificación de tipo `combo` que premia a un miembro cuando completa una cantidad configurada de tareas de una misma categoría dentro de la misma semana. El Owner del grupo lo registra desde la pestaña **Bonus rules** y el bonus se aplica al repartir los puntos de la tarea que alcanza el objetivo.

El combo no crea tareas ni asigna participantes: configura una `BonusRule` que el motor de bonificaciones evalúa cuando una entrega se aprueba. El objetivo es incentivar la constancia semanal dentro de una categoría, por ejemplo completar tres tareas de limpieza entre el lunes y el domingo para obtener un multiplicador adicional.

En el modelo de grupos, el rol de Owner se representa con `GroupRole.ADMIN`. Por eso, las operaciones de alta y baja de combos exigen que el usuario autenticado sea administrador del grupo; el resto de los miembros puede consultar las reglas activas.

## Flujo de registro

1. El Owner ingresa a `/groups/:id/bonus-rules` desde la pestaña **Bonus rules** del grupo.
2. La pantalla lista las reglas activas. El botón **Add rule** solo se muestra si el usuario es `ADMIN` del grupo.
3. En el formulario se elige el tipo **Combo**. Además de los campos comunes (`Name`, `Action` y `Value`), se habilitan:
   - **Category:** selector con las categorías existentes del grupo.
   - **Tasks to complete:** cantidad de tareas necesarias para completar el combo; comienza en `2` y no admite valores menores.
4. Al enviar, el formulario valida los datos y arma el cuerpo polimórfico con `"type": "combo"`.
5. El backend deserializa el pedido como `CreateComboRuleDTO`, valida los campos, comprueba que el usuario sea administrador y busca la categoría dentro del grupo.
6. Si la categoría existe y los datos son válidos, se crea un `ComboRule`, se persiste y se devuelve `201 Created` con el `ComboRuleDTO`.
7. La pantalla invalida la consulta de reglas y muestra el combo en la lista con su categoría, la cantidad de tareas requeridas y la leyenda **Resets weekly**.

La categoría se elige desde el listado del grupo, de modo que el flujo normal no permite escribir una categoría inexistente. Aun así, el backend vuelve a resolverla antes de crear la regla, porque la API puede invocarse directamente.

## Validaciones del registro

El formulario y el backend comparten las mismas reglas. El frontend bloquea el envío y muestra el error junto al campo; el backend responde con `400 Bad Request` y un `application/problem+json` cuyo arreglo `errors` contiene el campo y el motivo.

| Validación | Frontend | Backend |
| --- | --- | --- |
| Categoría obligatoria | `Category is required for a combo rule` | `400`: `Task category is required` si falta el campo. Un texto vacío se resuelve como categoría inexistente (`404`). |
| Cantidad de tareas obligatoria | El campo es obligatorio; el formulario no envía el combo sin valor | `400`: `Required tasks are required` |
| Cantidad de tareas mínima | `Required tasks must be a whole number greater than or equal to 2` | `400`: `Required tasks must be at least 2` por `@Min(2)`. Además, la tabla `group_combo_rules` tiene la restricción `required_tasks >= 2`. |
| Bonus mayor que cero | `Value must be a positive number` | `400`: `Value must be positive` por `@Positive`; si falta, `Value is required`. |
| Nombre de la regla | `Rule name cannot be blank` | `400`: `Rule name cannot be blank` por `@NotBlank`. |
| Acción matemática | El selector siempre tiene un valor (`SUM` o `PRODUCT`) | `400`: `Action type is required` si falta. |
| Categoría existente en el grupo | El selector solo ofrece las categorías del grupo. Si la consulta falla o no hay categorías, se deshabilita y se muestra el error | `404 Not Found` con detalle `No such category` si el nombre no coincide con ninguna categoría del grupo. |
| Usuario autorizado | El botón **Add rule** solo aparece para un `ADMIN` | `403 Forbidden` si el usuario autenticado no es administrador del grupo. |
| Autenticación | La ruta requiere sesión iniciada | `401 Unauthorized` sin un JWT válido. |
| Formato del pedido | — | `400` con tipo `urn:product-example:problem:malformed-request` si el JSON está malformado o el tipo de regla no es reconocido. |

La categoría se busca por coincidencia exacta con el nombre de alguna categoría del grupo (`GroupCategory.getName()`). Como el formulario envía el nombre tal como lo devuelve el listado, el flujo normal no depende de que el usuario recuerde la ortografía.

## Modelo y persistencia

`ComboRule` es una subclase de `BonusRule` dentro de la jerarquía sellada de reglas de bonificación. La herencia se persiste con estrategia `JOINED`:

| Tabla | Contenido |
| --- | --- |
| `group_bonus_rules` | Datos comunes de toda regla: `id`, `group_id`, `name`, `action`, `bonus_value` y `active`. |
| `group_combo_rules` | Datos propios del combo: `rule_id` (PK y FK a la regla base), `group_id`, `category` y `required_tasks`. |

La tabla del combo tiene una clave foránea compuesta `(group_id, category)` hacia `group_category(group_id, name)`, lo que vincula la regla con una categoría concreta del mismo grupo. El constructor y `setCategory` también verifican que la categoría pertenezca al grupo de la regla; si no, se rechaza la operación.

`ComboRule` guarda la categoría como `GroupCategory` y expone el nombre mediante el mapeo a `ComboRuleDTO`. La restricción `required_tasks >= 2` queda definida tanto en la entidad como en la base de datos. Las reglas se crean con `active = true`; la baja desde la API no elimina la fila, sino que marca `active = false`, por lo que deja de listarse y de aplicarse.

El mapeo a DTO usa el patrón Visitor de `BonusRuleMapper`: cada subtipo decide su DTO concreto. Para un combo se devuelve `ComboRuleDTO` con `type = "combo"`, `taskCategory`, `requiredTasks`, `name`, `action`, `value` y `active`.

## Aplicación del bonus y ventana semanal

Cuando una entrega se aprueba y se reparten los puntos, `TaskServiceImpl` obtiene las reglas activas del grupo y aplica las que cumplen su condición. Para un combo:

1. `appliesToTask(task)` comprueba que la tarea pertenezca a la misma categoría del grupo que la regla.
2. `meetsConditionForBonus(submission)` cuenta las entregas **aprobadas** del miembro que envió la submission, de esa misma categoría, creadas dentro de la semana actual.
3. La semana comienza el **lunes a las 00:00 UTC** y termina el lunes siguiente a la misma hora. El límite se calcula a partir de `TaskSubmission.createdAt`, no de la fecha de aprobación.
4. El bonus se otorga cuando la cantidad de entregas aprobadas de la semana es **exactamente** igual a `requiredTasks`.
5. Al cumplirse la condición se aplica la acción configurada sobre los puntos base: `SUM` suma `value` y `PRODUCT` multiplica por `value`.

La comparación por igualdad evita que el combo se otorgue más de una vez en la misma semana sin necesidad de guardar un estado auxiliar de “bonus ya entregado”. Si el miembro sigue completando tareas de la categoría, el contador supera el umbral y la condición deja de cumplirse. Al comenzar una nueva semana, el conteo vuelve a cero y el combo puede volver a otorgarse.

La condición se evalúa sobre la persona que envió la submission (`submission.getSubmitter()`). Cuando se cumple, el bonus se incorpora al reparto de puntos de la tarea y, por lo tanto, alcanza a todos sus participantes, igual que cualquier otra `BonusRule` activa.

La vista previa de bonificaciones (`TaskBonusPreviewDTO`) usa `wouldApplyTo`: cuenta las entregas aprobadas de la semana y suma la submission que se está simulando. El combo se muestra como aplicable cuando esa suma es exactamente `requiredTasks`, es decir, cuando enviar la tarea actual completaría el combo. El detalle de la tarea muestra el valor final y las reglas que aplicarían; el listado marca las tareas que tienen reglas de bonificación activas.

## API

Los combos se gestionan con los mismos endpoints polimórficos que el resto de reglas de bonificación. No existe una ruta exclusiva para combos.

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `GET /groups/{groupId}/bonus-rules` | Requiere JWT y ser miembro del grupo. | Devuelve las reglas activas del grupo. Cada combo incluye `taskCategory`, `requiredTasks`, `name`, `action`, `value` y `active`. Responde `200 OK`. | `401 Unauthorized`, `403 Forbidden` si no es miembro y `404 Not Found` si el grupo no existe. |
| `POST /groups/{groupId}/bonus-rules` | Requiere JWT y rol `ADMIN` en el grupo. | Crea la regla indicada por `type`. Para un combo recibe `taskCategory`, `requiredTasks`, `value`, `name` y `action`. Responde `201 Created` con el `ComboRuleDTO`. | `400 Bad Request` por datos inválidos o JSON malformado, `401 Unauthorized`, `403 Forbidden` si no es administrador y `404 Not Found` si el grupo o la categoría no existen. |
| `DELETE /groups/{groupId}/bonus-rules/{ruleId}` | Requiere JWT y rol `ADMIN` en el grupo. | Desactiva la regla (`active = false`). Responde `204 No Content`. | `401 Unauthorized`, `403 Forbidden` si no es administrador y `404 Not Found` si el grupo o la regla no existen. |

Ejemplo de alta de un combo:

```json
{
  "type": "combo",
  "name": "Combo de limpieza semanal",
  "action": "PRODUCT",
  "value": 1.5,
  "taskCategory": "Tareas del hogar",
  "requiredTasks": 3
}
```

La respuesta `201` tiene la misma forma que el resto de reglas, discriminada por `type`:

```json
{
  "id": 12,
  "groupId": 1,
  "type": "combo",
  "taskCategory": "Tareas del hogar",
  "requiredTasks": 3,
  "name": "Combo de limpieza semanal",
  "action": "PRODUCT",
  "value": 1.5,
  "active": true
}
```

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/bonus/rules/` | `ComboRule.java` | Entidad del combo: categoría, tareas requeridas, conteo semanal y aplicación del bonus. |
| `model/bonus/rules/` | `BonusRule.java` | Clase base sellada con el contrato común de las reglas y el Visitor. |
| `model/bonus/` | `BonusRuleMapper.java`, `BonusAction.java` | Mapeo de cada subtipo a su DTO y operaciones `SUM`/`PRODUCT`. |
| `schemas/bonus/rules/` | `CreateComboRuleDTO.java`, `ComboRuleDTO.java`, `CreateBonusRuleRequest.java` | Contrato de alta, contrato de salida y discriminador polimórfico por `type`. |
| `controllers/` | `GroupBonusRuleRestController.java` | Endpoints `GET`, `POST` y `DELETE` de reglas del grupo. |
| `services/` | `BonusRuleServiceImpl.java` | Autorización, resolución de la categoría dentro del grupo y persistencia de la regla. |
| `services/` | `TaskServiceImpl.java` | Evaluación de reglas activas al aprobar una entrega y cálculo de la vista previa. |
| `services/repositories/` | `BonusRuleRepository.java` | Búsqueda de reglas activas por grupo y de la regla por grupo para la baja. |
| `model/groupcategory/` | `GroupCategory.java` | Categoría del grupo referenciada por el combo. |
| `frontend/src/components/BonusRules/` | `BonusRules.tsx`, `BonusRuleForm.tsx`, `bonus-rule-options.ts` | Listado, formulario condicional por tipo, opciones de acción y descripciones. |
| `frontend/src/screens/` | `BonusRulesScreen.tsx` | Pantalla de reglas de bonificación del grupo. |
| `frontend/src/` | `Navigation.tsx`, `components/DashboardShell/DashboardShell.tsx` | Ruta `/groups/:id/bonus-rules` y pestaña **Bonus rules**. |
| `frontend/src/api/` | `model/bonus-rules/*`, `schemas/CreateComboRuleDTO.zod.ts`, `schemas/ComboRuleDTO.zod.ts` | Cliente generado por Orval y validación de los contratos en el frontend. |
| `frontend/src/components/` | `TaskDetails/TaskDetails.tsx`, `TaskList/TaskItem.tsx` | Visualización de la vista previa de bonificaciones aplicables. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Dado un Owner de un grupo con tareas asociadas a una categoría, al crear un combo el sistema solicita el nombre de la categoría, la cantidad de tareas necesarias y el valor del bonus. | El formulario habilita `Category`, `Tasks to complete` y `Value` cuando el tipo es **Combo**. La categoría se elige entre las existentes del grupo y la cantidad comienza en `2`. |
| Si se intenta registrar un combo con datos faltantes, el sistema impide el registro y muestra un mensaje de error. | El esquema Zod del formulario bloquea el envío y muestra el error por campo. El backend responde `400` con un `ValidationProblemDetail` que detalla el campo y el motivo. |
| El combo debe estar compuesto por al menos dos tareas. | `CreateComboRuleDTO.requiredTasks` tiene `@Min(2)`; la entidad y la tabla `group_combo_rules` refuerzan la restricción con `required_tasks >= 2`; el formulario también valida el mínimo. |
| La categoría debe existir. | El formulario solo ofrece categorías del grupo. El backend busca la categoría por nombre dentro del grupo y responde `404 No such category` si no existe. |
| El bonus debe ser superior a cero. | `CreateComboRuleDTO.value` tiene `@Positive` y el formulario valida que sea un número positivo. |
| El combo debe premiar la finalización de varias tareas de la misma categoría en la misma semana. | `ComboRule` compara la categoría de la tarea y cuenta las entregas aprobadas del submitter dentro de la semana lunes–lunes en UTC. Al alcanzar exactamente `requiredTasks`, aplica el bonus. |
| Solo el Owner puede registrar combos. | El backend exige `ADMIN` mediante `groupService.requireAdmin`; la pantalla oculta **Add rule** a los demás roles. |

## Decisiones de diseño

### 1. El combo es un subtipo de `BonusRule`

- **Contexto:** el sistema ya tenía un mecanismo de reglas de bonificación con alta, baja, listado, vista previa y aplicación al aprobar una tarea.
- **Decisión:** modelar el combo como una subclase de `BonusRule` dentro de la jerarquía sellada, con su propio DTO y su propia condición de aplicación.
- **Alternativas consideradas:** crear un módulo independiente de combos con su propio ciclo de vida; eso duplicaría la autorización, el listado y el motor de aplicación.
- **Motivo:** el combo reutiliza el flujo existente y convive con las demás reglas sin agregar una ruta ni una pantalla paralela.

### 2. La categoría se identifica por el nombre dentro del grupo

- **Contexto:** las tareas y las categorías ya usan una clave natural `(group_id, name)`, y la API de tareas envía el nombre de la categoría.
- **Decisión:** `CreateComboRuleDTO` recibe `taskCategory` como nombre, el servicio lo resuelve entre las categorías del grupo y la entidad guarda una referencia a `GroupCategory` con clave foránea compuesta.
- **Alternativas consideradas:** recibir el ID de la categoría; obligaría al formulario a manejar dos identificadores y rompería la coherencia con el resto de la API.
- **Motivo:** el nombre es el identificador que ya se muestra y se usa en el grupo, y la clave foránea impide que la regla quede asociada a una categoría de otro grupo.

### 3. La semana se calcula desde la fecha de creación de la entrega

- **Contexto:** el combo debe reiniciarse cada semana sin guardar contadores por miembro ni ejecutar tareas de limpieza.
- **Decisión:** calcular la ventana en el momento de la evaluación, desde el lunes a las 00:00 UTC hasta el lunes siguiente, y contar las entregas cuyo `createdAt` cae dentro de ese rango.
- **Alternativas consideradas:** guardar un contador semanal por miembro y categoría; requeriría actualizarlo de forma transaccional y resetearlo con un proceso programado.
- **Motivo:** el conteo derivado del historial de entregas no tiene estado auxiliar y siempre refleja la realidad de la base.

### 4. El bonus se dispara al alcanzar exactamente el umbral

- **Contexto:** el bonus debe otorgarse una sola vez por semana, aunque el miembro siga completando tareas de la misma categoría.
- **Decisión:** `meetsConditionForBonus` devuelve `true` solo cuando el conteo es igual a `requiredTasks`. En la vista previa, `wouldApplyTo` suma la submission simulada y compara con el mismo umbral.
- **Alternativas consideradas:** guardar una bandera de “bonus otorgado” por regla, miembro y semana; agrega una entidad nueva y un estado que puede desincronizarse.
- **Motivo:** la igualdad exacta hace que el bonus se otorgue en la entrega que completa el combo y no en las siguientes, y el reinicio semanal surge naturalmente del conteo.

### 5. Solo cuentan las entregas aprobadas

- **Contexto:** una entrega pendiente o rechazada no representa una tarea completada y no debería acercar al miembro al combo.
- **Decisión:** el conteo filtra por `TaskSubmissionStatus.APPROVED` antes de comparar con `requiredTasks`.
- **Alternativas consideradas:** contar todas las entregas o contar solo las aprobadas al momento de la aprobación; la primera opción permitiría completar combos con envíos rechazados.
- **Motivo:** el combo premia trabajo efectivamente aprobado, en línea con el resto de las reglas de bonificación.

### 6. La validación se refuerza en tres capas

- **Contexto:** el formulario puede omitirse y la API puede invocarse directamente.
- **Decisión:** el formulario valida con Zod, el DTO valida con Bean Validation y la tabla impone `required_tasks >= 2` como última barrera.
- **Alternativas consideradas:** validar solo en el frontend o solo en el servicio; cualquiera de las dos deja pasar pedidos inválidos por la API.
- **Motivo:** cada capa protege un punto distinto del flujo y los mensajes de error quedan alineados entre la interfaz y la API.

### 7. La autorización se aplica en el backend y se refleja en la interfaz

- **Contexto:** ocultar el botón no impide que un miembro invoque el endpoint directamente.
- **Decisión:** `BonusRuleServiceImpl` llama a `requireAdmin` antes de crear o eliminar una regla, y `BonusRules` solo muestra las acciones de administración cuando el rol del miembro es `ADMIN`.
- **Alternativas consideradas:** confiar únicamente en la interfaz; dejaría la creación de combos abierta a cualquier miembro.
- **Motivo:** la interfaz ofrece una experiencia coherente y el backend mantiene la regla de negocio aunque se omita la pantalla.

## Pruebas

| Archivo | Qué verifica |
| --- | --- |
| `backend/src/test/java/.../ComboRuleIntegrationTest.java` | Crea un combo por `POST /groups/{groupId}/bonus-rules` usando la categoría por defecto del grupo y comprueba que se persiste sin errores. |
| `backend/src/test/java/.../controllers/GroupBonusRuleRestControllerTest.java` | Rechaza un combo sin `requiredTasks` y con `requiredTasks = 1`, verificando el campo y el mensaje; también cubre el `403` de un usuario que no es administrador y el `401` sin autenticación. |
| `backend/src/test/java/.../services/BonusRuleServiceTest.java` | Verifica que el alta de un combo persiste un `ComboRule` con la cantidad de tareas indicada y devuelve un `ComboRuleDTO`; también cubre el listado y el mapeo de la categoría. |
| `backend/src/test/java/.../model/bonus/BonusRuleMapperTest.java` | Comprueba que un `ComboRule` se mapea al subtipo `ComboRuleDTO` con `type`, `taskCategory` y `requiredTasks`. |
| `backend/src/test/java/.../config/OpenApiConfigurationTest.java` | Verifica que `CreateBonusRuleRequest` y `BonusRuleDTO` se documenten como `oneOf` con discriminador `type`, sin herencia `allOf`. |
| `frontend/src/components/BonusRules/BonusRuleForm.test.tsx` | Comprueba que el formulario envía la forma exacta del pedido de combo (`type`, `name`, `action`, `value`, `requiredTasks`, `taskCategory`). |

La creación, las validaciones de alta, el mapeo y el contrato del frontend están cubiertos por pruebas automatizadas. No hay una prueba dedicada que simule el paso de una semana completa para verificar el reinicio del conteo y la no duplicación del bonus; se recomienda agregar un test unitario de `ComboRule` con entregas aprobadas en semanas distintas.

## Alcance y consideraciones

- La semana se define en **UTC**. Si el grupo opera en otra zona horaria, el reinicio puede no coincidir con la medianoche del lunes local.
- El conteo usa la fecha de creación de la entrega, no la fecha de aprobación. Una entrega creada el domingo y aprobada el lunes cuenta para la semana anterior.
- El combo solo se dispara en la entrega que alcanza exactamente el umbral. Si la regla se crea cuando el miembro ya superó esa cantidad en la semana, no se otorga retroactivamente hasta la semana siguiente.
- Las reglas eliminadas se desactivan; los puntos ya otorgados no se recalculan ni se revierten.
- La condición del combo se mide sobre el submitter de la entrega. Si se cumple, el bonus se aplica al reparto de puntos de la tarea y alcanza a todos sus participantes.
- Los combos conviven con las demás reglas activas y se aplican de forma acumulativa, igual que cualquier otra `BonusRule`.
- La categoría se resuelve por coincidencia exacta con el nombre dentro del grupo. El formulario toma el valor del listado de categorías, por lo que el flujo normal no requiere que el usuario escriba el nombre.
