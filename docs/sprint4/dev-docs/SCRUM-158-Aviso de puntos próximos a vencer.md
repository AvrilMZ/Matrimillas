# Aviso de puntos próximos a vencer

## Aviso por correo electrónico

Se agrega un proceso diario que envía un correo electrónico a cada integrante cuando tiene puntos que vencen dentro de `app.points.expiring-soon` (por defecto 7 días). El correo incluye la cantidad de puntos, la fecha de vencimiento y el grupo. El envío se realiza mediante `PointExpirationNoticeMailService`, que utiliza `JavaMailSender` y la dirección configurada en `app.mail.from`.

## Deduplicación del aviso

Para evitar avisos repetidos, cada lote en `PointMovement` incorpora `expirationNoticeSentAt`. Tras enviar el correo, se marca cada lote incluido con la fecha y hora del envío. En las siguientes ejecuciones, la consulta `findPendingExpirationNoticeLots` excluye los lotes que ya tienen `expirationNoticeSentAt` informado, por lo que no se envía un segundo aviso por los mismos puntos.

## Exclusión de puntos consumidos

La consulta de lotes elegibles filtra por `remainingAmount > 0`. Si el integrante consume esos puntos antes de la fecha del aviso (por canje, transferencia o liquidación), el remanente del lote queda en cero y el proceso diario ya no lo considera, por lo que no se envía correo.

## Proceso programado

El método `notifyExpiringPoints` se ejecuta según `app.points.expiration-notice-cron` (por defecto una vez por día). Recorre los lotes pendientes, agrupa por integrante, grupo y fecha de vencimiento, envía un correo por cada grupo y fecha, y marca los lotes notificados.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/movement/` | `PointMovement.java` | Agrega `expirationNoticeSentAt` al lote para registrar el envío del aviso. |
| `services/` | `PointMovementServiceImpl.java` | Implementa `notifyExpiringPoints`, la búsqueda de lotes elegibles, el marcado posterior al envío y la exclusión de lotes consumidos. |
| `services/` | `PointExpirationNoticeMailService.java` | Construye y envía el correo con la cantidad, la fecha de vencimiento y el grupo. |
| `services/repositories/` | `PointMovementRepository.java` | Consulta lotes con vencimiento próximo, remanente positivo y aviso no enviado. |
| `src/main/resources/`, `src/test/resources/` | `application.properties` | Define `app.points.expiring-soon` y `app.points.expiration-notice-cron`. |

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| Tengo puntos que vencen en 7 días y, al correr el proceso diario, recibo un mail con la cantidad, la fecha de vencimiento y el grupo | `notifyExpiringPoints` busca lotes con `expiresAt` dentro de `app.points.expiring-soon`, `remainingAmount > 0` y sin aviso enviado; `PointExpirationNoticeMailService` envía el correo con esos datos. |
| Ya recibí el aviso por esos puntos y el proceso vuelve a correr; no recibo otro aviso por los mismos puntos | Tras el envío se marca `expirationNoticeSentAt` en cada lote; la consulta excluye los lotes ya notificados. |
| Consumí esos puntos antes de los 7 días previos; al llegar la fecha del aviso no se envía mail | La consulta filtra por `remainingAmount > 0`; si los puntos fueron consumidos, el lote queda excluido. |