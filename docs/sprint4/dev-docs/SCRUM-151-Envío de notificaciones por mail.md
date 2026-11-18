# Envío de notificaciones por mail

## Funcionamiento general

Los avisos importantes de un grupo son comunicados vía mail a los integrantes involucrados. El envío de un aviso consta de tres partes, conectadas por eventos de Spring:

```
servicio ──publishEvent──> evento ──> plantilla (@EventListener) ──> NotificationMailService ──> JavaMailSender
```

1. **El servicio** anuncia qué pasó, publicando un evento con `ApplicationEventPublisher.publishEvent(...)`.
2. **La plantilla** escucha el evento con `@EventListener`, selecciona a los destinatarios y arma el asunto y cuerpo en un `NotificationMail`.
3. **`NotificationMailService`** recibe el `NotificationMail` ya armado, verifica que el destinatario esté habilitado (no suspendido ni eliminado) y lo envía.

El asunto de cada mail indica el grupo y el evento (`[Grupo] ...`) y el cuerpo incluye un link a la pantalla correspondiente, armado a partir de `app.frontend-url`.

## Cómo agregar una notificación nueva

1. Crear el evento en `events/`: un `public record` con los datos necesarios.
2. Publicarlo desde el servicio en el que ocurre el evento con `eventPublisher.publishEvent(new EventoCreado(...))`.
3. Crear la plantilla en `services/notifications/`: una clase `@Component` con un método `@EventListener void on(EventoCreado event)` que arme un `NotificationMail` por destinatario y llame a `notificationMailService.sendNotification(...)`.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `services/notifications/` | `NotificationMail.java` | Record con el mail ya armado: destinatario, asunto y cuerpo. |
| `services/notifications/` | `NotificationMailService.java` | Envía el mail, filtrando destinatarios no habilitados y registrando envíos fallidos sin interrumpir la operación. |
| `common/time/` | `ArgentinaTime.java` | Se agrega `formatDateTime(Instant)` para que los mails que contengan fechas las muestren en hora argentina (`dd/MM/yyyy HH:mm`). |

## Decisiones de diseño

### 1. Separar la plantilla del envío

- **Contexto:** los servicios de mail existentes (`InvitationMailService`, `PasswordResetMailService`) arman y envían su mail en la misma clase.
- **Decisión:** un único `NotificationMailService` recibe un `NotificationMail` ya armado, y una plantilla por tipo de aviso.
- **Motivo:** permite agregar nuevos avisos sin modificar el servicio de envío.

### 2. Eventos de Spring como intermediarios

- **Contexto:** los servicios necesitan lanzar avisos sin depender de la lógica de mails.
- **Decisión:** publicar eventos con `ApplicationEventPublisher` y escucharlos con `@EventListener`.
- **Motivo:** los servicios no necesitan saber nada de mails: solo avisan qué pasó, y cada plantilla decide si manda un mail y a quién. Para sumar un aviso nuevo no hace falta tocar el servicio que lo dispara.

### 3. Paquete `services/notifications/`

- **Contexto:** la convención del proyecto es dejar los servicios sueltos en `services/` y package-private, porque se llaman entre sí.
- **Decisión:** todas las clases vinculadas a notificaciones van en `services/notifications/` (package-private).
- **Motivo:** gracias a los eventos como capa intermedia, ningún servicio fuera de `notifications/` depende de esas clases, por lo que pueden agruparse sin dejar de ser package-private.

### 4. El destinatario es un `User`

- **Contexto:** no se deben enviar mails a cuentas suspendidas o eliminadas.
- **Decisión:** `NotificationMail` recibe un `User` en lugar de una dirección de mail, y el servicio chequea `isEnabled()`.
- **Motivo:** el filtro por estado de cuenta queda en un único lugar.

### 5. Hora argentina con `ArgentinaTime.formatDateTime`

- **Contexto:** el back corre en UTC, por lo que una fecha mostrada sin conversión no refleja la hora real en Argentina. El método existente `toLocalDate` no alcanza porque no incluye la hora, lo cual es necesario para mostrar en mails.
- **Decisión:** agregar `formatDateTime(Instant)` a `ArgentinaTime`.
- **Motivo:** cualquier plantilla de mail muestra fechas en hora argentina llamando a la nueva función.

### 6. Si falla el envío de un mail, la operación sigue igual

- **Contexto:** la plantilla se ejecuta en el mismo momento que la acción que dispara el aviso. Si el servidor de mail falla y el error no se atrapa, también falla la operación.
- **Decisión:** `sendNotification` atrapa `MailException` y lo registra en los logs con `@Slf4j`.
- **Motivo:** que no salga un mail no debería impedirle al usuario concluir con la operación que estaba realizando. Con el registro en los logs, si un mail no llega, se puede ver qué pasó.

## Criterios de aceptación

| Criterio | Implementación |
| --- | --- |
| El asunto indica el grupo y el evento, y el cuerpo incluye un link a la pantalla correspondiente | Cada plantilla arma el asunto como `[Grupo] ...` y el link a partir de `app.frontend-url`. |
| Un usuario suspendido o eliminado no recibe mails | `NotificationMailService` no envía mails si `recipient.isEnabled()` es falso. |
| Un tipo de notificación nuevo se agrega con su plantilla y su evento, sin modificar el servicio de envío | `NotificationMailService` envía cualquier `NotificationMail`, sin importar de qué aviso sea. |
| Las fechas de los mails están en hora argentina | Las plantillas usan `ArgentinaTime.formatDateTime`. |
