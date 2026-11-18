# Vencimiento automático de puntos

## Registro de lotes y vencimiento

Cada movimiento que acredita puntos se registra como un lote en `PointMovement`. Además de `amount` y `createdAt`, el lote conserva `obtainedAt`, `expiresAt` y `remainingAmount`: la fecha de adquisición, la fecha de vencimiento y los puntos que todavía no fueron consumidos. Los movimientos negativos no generan un lote: su `expiresAt` es `null` y su `remainingAmount` queda en cero.

`PointMovementServiceImpl.recordMovement` centraliza el alta de movimientos. Para importes positivos crea el lote con `obtainedAt = now` y `expiresAt = now + app.points.validity`; la vigencia por defecto es `PT720H` (30 días). Las tareas aprobadas, incluidas las bonificaciones que ajustan el importe final, y las transferencias recibidas pasan por este servicio, por lo que todos los puntos acreditados quedan sujetos al mismo vencimiento. Los canjes de recompensas usan el mismo servicio para registrar el consumo.

## Consumo y vencimiento automático

Antes de registrar un consumo, `PointMovementServiceImpl` ejecuta `expirePoints` para procesar los lotes del miembro que ya vencieron. Luego `consumePoints` recorre los lotes disponibles ordenados por `expiresAt`, después por `obtainedAt` y finalmente por `id`; de esa forma, los canjes y las transferencias consumen primero los puntos que vencen antes. La consulta `findAvailableLotsByMemberId` implementa ese orden y excluye los lotes vencidos.

Si existen lotes vencidos, `expirePoints` pone su `remainingAmount` en cero y calcula cuánto de ese total todavía respalda un saldo positivo. Ese importe se descuenta del saldo global del usuario y se registra como un movimiento negativo de tipo `EXPIRATION`, motivo `Vencimiento`, con la cantidad vencida en la descripción. El cálculo se limita al saldo positivo del miembro en el grupo para no descontar dos veces puntos que ya fueron gastados o liquidados.

Además del vencimiento perezoso, `expirePointsForAllMembers` recorre las membresías activas y ejecuta el mismo cálculo según `app.points.expiration-cron`, por defecto una vez por hora. Las liquidaciones por salida o expulsión ponen en cero los lotes restantes en `GroupMemberSettlementServiceImpl.settle` para que esos puntos no vuelvan a vencer.

## Saldo y próximos vencimientos

La operación `GET /groups/{groupId}/balance` devuelve `PointBalanceDTO`. `PointBalanceServiceImpl` ejecuta primero el vencimiento, obtiene el saldo actual mediante `GroupMemberSettlementService.calculateCurrentPoints` y consulta los lotes futuros con `getUpcomingExpirations`.

La respuesta incluye `groupBalance`, `expiringSoonPoints`, `nextExpirationDate`, `nextExpirationPoints` y `upcomingExpirations`. `expiringSoonPoints` suma los vencimientos que caen dentro de `app.points.expiring-soon` (por defecto `PT168H`, 7 días); `nextExpirationDate` y `nextExpirationPoints` describen el primer vencimiento; `upcomingExpirations` agrupa los importes por fecha en objetos `PointExpirationDTO` con `expiresAt` y `amount`.

## Acceso desde la interfaz

La pantalla `Movements` (ruta `/groups/:id/movements`) muestra una tarjeta «Balance and expirations» con el saldo del grupo, los puntos que vencen pronto, la próxima fecha de vencimiento y el detalle de los próximos vencimientos. Debajo, la tarjeta «Your movements» mantiene el historial y agrega la fecha de vencimiento a cada movimiento acreditado.

`PointMovements` consulta `GET /groups/{groupId}/balance` y `GET /groups/{groupId}/movements` mediante el cliente generado por Orval. Si una de las consultas falla, muestra el mensaje devuelto por la API; mientras carga, presenta un estado de carga y, si no hay vencimientos próximos, informa que no hay puntos por vencer en ese período.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/movement/` | `PointMovement.java`, `PointMovementType.java` | Incorpora las fechas y el saldo remanente al movimiento y agrega el tipo `EXPIRATION`. |
| `schemas/movement/` | `PointMovementDTO.java`, `PointBalanceDTO.java`, `PointExpirationDTO.java` | Expone las fechas del lote, el saldo del grupo y los vencimientos agrupados por fecha. |
| `controllers/` | `PointBalanceRestController.java` | Expone `GET /groups/{groupId}/balance` y delega en el servicio de saldo. |
| `services/` | `PointMovementServiceImpl.java`, `PointBalanceServiceImpl.java`, `TransferServiceImpl.java`, `RewardServiceImpl.java`, `TaskServiceImpl.java`, `GroupMemberSettlementServiceImpl.java` | Implementa lotes, consumo por vencimiento, vencimiento perezoso y programado, saldo y disparadores en transferencias, canjes, tareas y liquidaciones. |
| `services/repositories/` | `PointMovementRepository.java`, `GroupMemberRepository.java` | Consulta lotes vencidos y disponibles, limpia remanentes y obtiene las membresías activas para el job. |
| `src/main/resources/`, `src/test/resources/` | `application.properties` | Define `app.points.validity`, `app.points.expiring-soon` y `app.points.expiration-cron`; la configuración de tests desactiva el job con `-`. |
| `screens/` | `MovementsScreen.tsx` | Registra la pantalla de movimientos del grupo. |
| `components/` | `PointMovements.tsx`, `PointMovements.module.css`, `PointMovements.test.tsx` | Muestra el saldo, los próximos vencimientos y el historial; cubre la vista con pruebas. |
| `api/model/movements/`, `api/schemas/` | `get-balance.ts`, `PointBalanceDTO.zod.ts`, `PointExpirationDTO.zod.ts`, `PointMovementDTO.zod.ts` | Cliente y validaciones generadas para el saldo y los movimientos. |
| `backend/src/test/` | `PointMovementServiceTest.java`, `PointBalanceServiceTest.java`, `PointBalanceRestControllerTest.java` | Verifica lotes, consumo, vencimiento, saldo y contrato HTTP. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Los puntos acreditados guardan fecha de adquisición y vencimiento | `PointMovementServiceImpl.recordMovement` crea lotes con `obtainedAt`, `expiresAt` y `remainingAmount`; la vigencia se toma de `app.points.validity`. |
| Los canjes y transferencias consumen primero los puntos que vencen antes | `consumePoints` recorre `findAvailableLotsByMemberId` ordenado por vencimiento; `RewardServiceImpl` y `TransferServiceImpl` registran el consumo mediante `recordMovement`. |
| Los puntos vencidos se descuentan del saldo y se registran como «Vencimiento» | `expirePoints` limpia los lotes vencidos, descuenta el saldo y crea un movimiento `EXPIRATION` con motivo `Vencimiento`. |
| No se descuentan dos veces puntos ya gastados o liquidados | El importe se limita al saldo positivo del miembro y `GroupMemberSettlementServiceImpl.settle` limpia los remanentes al liquidar. |
| Los puntos recibidos por transferencia vencen desde la fecha de la transferencia | `TransferServiceImpl` registra el movimiento positivo del receptor con `recordMovement`, que calcula `expiresAt` desde ese momento. |
| El saldo del grupo informa puntos próximos a vencer y su fecha | `GET /groups/{groupId}/balance` devuelve `expiringSoonPoints`, `nextExpirationDate` y `upcomingExpirations`; `PointMovements` los muestra. |
| El vencimiento se ejecuta automáticamente | `expirePointsForAllMembers` corre según `app.points.expiration-cron` y las operaciones de saldo y movimientos ejecutan `expirePoints` antes de calcular. |

## API

| Método y ruta | Autenticación | Comportamiento | Errores |
| --- | --- | --- | --- |
| `GET /groups/{groupId}/balance` | Requiere JWT y que el usuario pertenezca al grupo. | Devuelve `PointBalanceDTO` con el saldo del grupo, los puntos próximos a vencer, la próxima fecha y el detalle de vencimientos; responde `200 OK`. | `400 Bad Request`: `groupId` inválido. <br/>`401 Unauthorized`: falta un JWT válido o la cuenta no está habilitada. <br/>`403 Forbidden`: el usuario no pertenece al grupo. <br/>`404 Not Found`: no existe el grupo. |

## Decisiones de diseño

### 1. Los puntos se guardan como lotes dentro del movimiento

- **Contexto:** para consumir primero lo que vence antes y saber qué puntos expiran, no alcanza con el saldo agregado.
- **Decisión:** agregar `obtainedAt`, `expiresAt` y `remainingAmount` a `PointMovement` en lugar de crear una entidad separada.
- **Motivo:** mantiene el historial existente, permite calcular el remanente por lote y evita duplicar la fuente de verdad de los movimientos.

### 2. El vencimiento combina lazy evaluation y job programado

- **Contexto:** un job horario puede dejar una ventana en la que el saldo consultado todavía incluye puntos vencidos.
- **Decisión:** ejecutar `expirePoints` antes de las operaciones que leen o consumen puntos y además programar `expirePointsForAllMembers`.
- **Motivo:** la respuesta es consistente al momento de la consulta y los puntos terminan de procesarse aunque nadie interactúe con el grupo.

### 3. El vencimiento se limita al saldo positivo y las liquidaciones limpian lotes

- **Contexto:** un punto puede haber sido gastado o liquidado antes de su fecha de vencimiento; descontarlo otra vez produciría una doble pérdida.
- **Decisión:** calcular el vencimiento como el mínimo entre los puntos vencidos y el saldo positivo del miembro, y limpiar `remainingAmount` al liquidar una salida.
- **Motivo:** el descuento refleja solo puntos que aún respaldan el saldo y evita que una liquidación vuelva a procesar los mismos lotes.
