# Resumen mensual de cuenta por grupo

## Envío del resumen mensual

Cada integrante de un grupo activo recibe, al comenzar un nuevo mes, un correo electrónico por cada grupo al que pertenece con el resumen de su cuenta del mes anterior. El correo se construye como un resumen bancario: muestra el período, el saldo inicial, los créditos, los débitos y el saldo final.

El envío se realiza mediante `MonthlyAccountSummaryMailService`, que utiliza `JavaMailSender` y la dirección configurada en `app.mail.from`. El proceso recorre las membresías activas y envía un correo por cada integrante y grupo; si un integrante pertenece a varios grupos, recibe un correo independiente por cada uno.

## Cálculo del resumen

El resumen se calcula a partir del historial de movimientos del integrante en el grupo durante el período. Los créditos se agrupan por origen:

- tareas aprobadas (`TASK`);
- bonus y combos (`BONUS`);
- transferencias recibidas (`TRANSFER` positivas).

Los débitos se agrupan por origen:

- canjes de recompensas (`REWARD`);
- transferencias enviadas (`TRANSFER` negativas);
- vencimientos (`EXPIRATION`).

El saldo inicial es el saldo del integrante al comienzo del período, calculado como la suma de los movimientos anteriores al primer día del mes menos las liquidaciones registradas hasta esa fecha. El saldo final se obtiene aplicando los créditos y débitos del período sobre el saldo inicial. De esta forma, los totales del resumen coinciden con el historial de movimientos del período.

Si el integrante no tuvo movimientos en el mes, el resumen se envía igualmente indicando el saldo (inicial y final iguales) y sin líneas de créditos ni débitos.

## Proceso programado

El método `sendMonthlyAccountSummaries` se ejecuta según `app.points.monthly-summary-cron` (por defecto a las 00:00 del primer día de cada mes). Antes de calcular cada resumen se ejecuta el vencimiento de puntos (`expirePoints`) para que los movimientos `EXPIRATION` del período queden registrados. Luego se envía un correo por cada integrante y grupo activo.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/movement/` | `PointMovement.java`, `PointMovementType.java` | Fuente del historial de movimientos y de los tipos usados para clasificar créditos y débitos. |
| `schemas/movement/` | `PointMovementDTO.java` | Expone los movimientos del período para el cálculo y la verificación de totales. |
| `services/` | `MonthlyAccountSummaryServiceImpl.java`, `MonthlyAccountSummaryMailService.java` | Calcula el resumen por integrante y grupo y construye y envía el correo. |
| `services/` | `PointMovementServiceImpl.java`, `PointBalanceServiceImpl.java`, `GroupMemberSettlementServiceImpl.java` | Proveen el historial, el saldo actual y las liquidaciones necesarias para el cálculo. |
| `services/repositories/` | `PointMovementRepository.java`, `GroupMemberRepository.java`, `GroupMemberSettlementRepository.java` | Consultan movimientos por período, membresías activas y liquidaciones. |
| `src/main/resources/`, `src/test/resources/` | `application.properties` | Define `app.points.monthly-summary-cron`. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Pertenezco a un grupo activo y, al empezar un nuevo mes, recibo un mail por cada grupo con el resumen del mes anterior | `sendMonthlyAccountSummaries` se ejecuta según `app.points.monthly-summary-cron` y recorre las membresías activas, enviando un correo por cada integrante y grupo. |
| Recibo el resumen y, al abrirlo, veo el período, el saldo inicial, los créditos (tareas aprobadas, bonus y combos, transferencias recibidas), los débitos (canjes, transferencias enviadas, vencimientos) y el saldo final | `MonthlyAccountSummaryMailService` construye el correo con el período, el saldo inicial, los créditos agrupados por origen, los débitos agrupados por origen y el saldo final. |
| Se genera el resumen y, al calcular los totales, coincide con el historial de movimientos del período | El cálculo se basa en `PointMovement` del período, agrupando por `PointMovementType` y signo; el saldo final se deriva del saldo inicial más créditos menos débitos. |
| No tuve movimientos en el mes y, al generar el resumen, lo recibo igual indicando mi saldo | Si no hay movimientos en el período, se envía el correo con créditos y débitos en cero y el saldo inicial igual al saldo final. |

## Decisiones de diseño

### 1. Un correo por integrante y grupo

- **Contexto:** un integrante puede pertenecer a varios grupos y cada cuenta es independiente.
- **Decisión:** recorrer las membresías activas y enviar un correo separado por cada grupo.
- **Motivo:** mantiene el resumen acotado a la cuenta del integrante en ese grupo y evita mezclar saldos entre grupos.

### 2. El resumen se deriva del historial de movimientos

- **Contexto:** los totales deben coincidir con el historial del período.
- **Decisión:** calcular créditos y débitos a partir de `PointMovement` filtrando por fecha y clasificando por tipo y signo.
- **Motivo:** evita duplicar la fuente de verdad y garantiza la coincidencia con el historial.

### 3. Vencimiento previo al cálculo

- **Contexto:** los puntos vencidos deben aparecer como débitos del período.
- **Decisión:** ejecutar `expirePoints` antes de calcular el resumen.
- **Motivo:** asegura que los movimientos `EXPIRATION` correspondientes al período estén registrados.

### 4. Envío aunque no haya movimientos

- **Contexto:** el integrante necesita conocer su saldo incluso sin actividad.
- **Decisión:** enviar el correo con créditos y débitos en cero y el saldo indicado.
- **Motivo:** cumple el criterio de aceptación y mantiene la periodicidad del resumen.