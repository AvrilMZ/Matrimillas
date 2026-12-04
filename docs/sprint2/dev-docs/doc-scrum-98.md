# Transferencia de puntos

> **SCRUM-98**

Los integrantes de un grupo pueden transferirse puntos entre sí desde la pestaña **Transfers**, y cada transferencia queda en el historial del grupo. El saldo del emisor puede quedar en negativo hasta el límite de deuda del grupo ([SCRUM-42](debt-limit.md)).

## API

| Método y ruta                      | Descripción                                                   | Errores                                                                                                                           |
| ---------------------------------- | ------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| `POST /groups/{groupId}/transfers` | Transfiere puntos a otro integrante (`201`).                  | `400` monto ≤ 0 · `403` no es integrante · `404` destinatario fuera del grupo · `409` supera el límite o se transfiere a sí mismo |
| `GET /groups/{groupId}/transfers`  | Historial del grupo, del más reciente al más antiguo (`200`). | `403` no es integrante · `404` grupo inexistente                                                                                  |

## Decisiones de diseño

### 1. Se debita antes de acreditar

- **Contexto:** una transferencia rechazada no debe modificar ningún saldo.
- **Decisión:** primero se debita al emisor; si supera el límite, se lanza la excepción antes de tocar cualquier saldo.

### 2. Cada transferencia se guarda como entidad

- **Contexto:** la historia pide un historial.
- **Decisión:** entidad `PointTransfer` (grupo, emisor, receptor, monto y fecha). Los usuarios se referencian por username, como en `GroupMember`.

### 3. El backend rechaza la auto-transferencia

- **Contexto:** el front no permite elegirse como destinatario, pero la API puede llamarse directamente.
- **Decisión:** el servicio valida que emisor y receptor sean distintos (`409`), así no se registran transferencias sin sentido.

### 4. Las transferencias tienen una pestaña propia

- **Decisión:** pestaña **Transfers**, visible para todos los integrantes, con el formulario y el historial. El saldo se muestra en la barra superior y se actualiza solo después de cada transferencia.
