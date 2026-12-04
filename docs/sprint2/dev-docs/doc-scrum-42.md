# Saldo y límite de deuda

> **SCRUM-42**

Cada usuario tiene un saldo de puntos que puede quedar en negativo hasta el límite de deuda que configura cada grupo. El saldo se ve en la barra superior de la app y el límite se configura en la pestaña **Settings** del grupo (solo el administrador).

## API

| Método y ruta                        | Descripción                                     | Errores                                                                    |
| ------------------------------------ | ----------------------------------------------- | -------------------------------------------------------------------------- |
| `PATCH /groups/{groupId}/debt-limit` | Configura el límite de deuda del grupo (`204`). | `400` valor negativo · `403` no es administrador · `404` grupo inexistente |

El límite se expone en `GroupDTO.debtLimit` y el saldo en `UserDTO.balance`.

## Decisiones de diseño

### 1. El saldo es del usuario y el límite, del grupo

- **Contexto:** un usuario puede estar en varios grupos.
- **Decisión:** el saldo vive en `User` (uno por usuario) y el límite en `Group` (igual para todos sus integrantes). Cada operación se valida contra el límite del grupo donde ocurre.
- **Alternativas consideradas:** límite por usuario; se descartó porque la historia indica que lo configura el owner del grupo.

### 2. `User.debit` recibe el límite como parámetro

- **Contexto:** la regla aplica al saldo del usuario, pero el límite depende del grupo.
- **Decisión:** `debit(monto, límite)`; el servicio obtiene el límite del grupo y se lo pasa.

### 3. El límite empieza en 0 y solo lo cambia el administrador

- **Decisión:** por defecto no se permite deuda; el grupo la habilita explícitamente desde Settings.
