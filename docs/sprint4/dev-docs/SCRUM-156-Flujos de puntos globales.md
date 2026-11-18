# Flujos de puntos globales

La pantalla de estadísticas globales muestra usuarios registrados, cuentas suspendidas, grupos activos, grupos disueltos y puntos en circulación. En esta historia se agregaron tres flujos históricos: positivos, negativos y netos. Se calculan desde `PointMovement` para reflejar todos los movimientos, no solo los saldos actuales. `pointsInCirculation` se mantiene como saldo actual y no se mezcla con los flujos. Las transferencias suman en los flujos brutos y se cancelan en el neto.

## API

`GET /admin/statistics`, disponible solo para `SUPERADMIN`.

```json
{
  "registeredUsers": 25,
  "suspendedAccounts": 3,
  "activeGroups": 4,
  "dissolvedGroups": 2,
  "pointsInCirculation": 1500,
  "positivePointsFlow": 4200,
  "negativePointsFlow": 2700,
  "netPointsFlow": 1500
}
```

| Campo | Cálculo |
| --- | --- |
| `positivePointsFlow` | Suma de los movimientos con `amount > 0`. |
| `negativePointsFlow` | Valor absoluto de la suma de los movimientos con `amount < 0`. |
| `netPointsFlow` | `positivePointsFlow - negativePointsFlow`. |
| `pointsInCirculation` | Suma de los balances actuales de los usuarios. |
| `dissolvedGroups` | Grupos con estado `DISSOLVED`; campo incorporado por otra historia del sprint. |

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `services/` | `GlobalStatisticsService.java` | Calcula los flujos y arma el DTO de estadísticas. |
| `services/repositories/` | `PointMovementRepository.java` | `sumPositiveAmount` y `sumNegativeAmount`. |
| `schemas/user/` | `GlobalStatisticsDTO.java` | Campos de flujos, circulación y grupos. |
| `controllers/` | `GlobalStatisticsController.java` | Expone `GET /admin/statistics` con `SUPERADMIN`. |
| `frontend/src/screens/` | `GlobalStatisticsScreen.tsx` | Tarjetas existentes y sección **Flujo histórico de puntos**. |
| `frontend/src/api/schemas/` | `GlobalStatisticsDTO.zod.ts` | Tipos generados por Orval. |

## Alcance

Separar el flujo de puntos negativos y positivos. La implementación expone ambos flujos y el neto en `GlobalStatisticsDTO`; `pointsInCirculation` conserva su significado.

## Patrones utilizados

| Patrón | Dónde | Uso |
| --- | --- | --- |
| **Service Layer** | `GlobalStatisticsService` | Orquesta el cálculo de estadísticas y arma la respuesta. |

## Decisiones de diseño

### 1. Calcular los flujos desde `PointMovement`

- **Contexto:** los saldos actuales no muestran cuánto se movió históricamente.
- **Decisión:** sumar los movimientos positivos y negativos desde el repositorio.
- **Motivo:** obtener flujos acumulados que coincidan con el historial real.

### 2. Mantener `pointsInCirculation` separado

- **Contexto:** el saldo actual y el flujo histórico responden a preguntas distintas.
- **Decisión:** no reutilizar `pointsInCirculation` para calcular los flujos.
- **Motivo:** evitar mezclar una foto del saldo con el acumulado de movimientos.

### 3. Exponer el flujo negativo como magnitud

- **Contexto:** la UI muestra el negativo con su signo y no necesita valores negativos en el DTO.
- **Decisión:** devolver `negativePointsFlow` como valor positivo y restarlo en el neto.
- **Motivo:** simplificar el formateo y mantener el mismo criterio en todos los clientes.

### 4. Extender el DTO y el endpoint existentes

- **Contexto:** ya existía una pantalla y un endpoint de estadísticas globales.
- **Decisión:** agregar los tres campos a `GlobalStatisticsDTO` y mantener `GET /admin/statistics`.
- **Motivo:** evitar un endpoint nuevo y conservar el contrato y la seguridad existentes.

### 5. Las transferencias suman en brutos y se cancelan en el neto

- **Contexto:** una transferencia genera un movimiento negativo y otro positivo.
- **Decisión:** incluir ambos en los flujos brutos y dejar que se cancelen en `netPointsFlow`.
- **Motivo:** reflejar la actividad total sin inflar el resultado neto.

Los flujos son acumulados históricos, sin parámetros de período. La cobertura backend se apoya en `GlobalStatisticsServiceTest` y `GlobalStatisticsControllerTest`; la verificación del frontend fue manual.
