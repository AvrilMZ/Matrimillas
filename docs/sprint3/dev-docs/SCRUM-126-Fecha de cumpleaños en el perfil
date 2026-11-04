# Fecha de cumpleaños en el perfil

> **SCRUM-126**

Al registrarse, el usuario carga su fecha de nacimiento (obligatoria). Se muestra en su perfil y la usa la regla de bonificación **Cumpleaños**: las tareas entregadas el día del cumpleaños suman los puntos extra que configuró el grupo.

## API

| Método y ruta | Cambio | Errores |
| --- | --- | --- |
| `POST /users` | Nuevo campo obligatorio `birthDate` (`"YYYY-MM-DD"`). | `400` si falta o es una fecha futura |
| `GET /user` | La respuesta incluye `birthDate`. | — |

## Decisiones de diseño

### 1. La fecha se guarda como `LocalDate`

- **Contexto:** solo importa el día, no la hora.
- **Decisión:** campo `birthDate` de tipo `LocalDate` en `User`; viaja como texto `"YYYY-MM-DD"`.
- **Motivo:** una fecha con hora cambia de día según UTC (como el resto de bonus rules). `LocalDate` no tiene hora, así que no se corre.

### 2. Obligatoria al registrarse, opcional en la base

- **Contexto:** la historia pide que sea obligatoria, pero el superadmin se crea al arrancar sin pasar por el registro.
- **Decisión:** `@NotNull` y `@Past` en `UserCreateDTO`; la columna admite `null`.
- **Motivo:** todo usuario que se registra tiene fecha. Sin fecha, la regla simplemente no aplica.

### 3. La regla usa UTC como el resto del sistema

- **Contexto:** las entregas se guardan como `Instant` (UTC) y hay que saber en qué día se hicieron.
- **Decisión:** `BirthdayRule` toma el día en UTC, igual que `WeekendRule`, `DateRule` y `ComboRule`.
- **Alternativas:** usar la hora de Argentina solo en esta regla.
- **Motivo:** todas las reglas tienen que coincidir en qué día es. Como contra, entre las 21:00 y las 24:00 de Argentina ya cuenta el día siguiente. Sería bueno unificar todo el sistema en hora argentina queda como mejora para el próximo sprint.

### 5. El bonus depende de quien entrega

- **Contexto:** la regla recibe la entrega (`TaskSubmission`), no a cada participante.
- **Decisión:** se usa el cumpleaños de quien hizo la entrega (`submitter`).
- **Alternativas:** evaluar el cumpleaños de cada participante por separado.
- **Motivo:** requería cambiar la interfaz `BonusRule` y el reparto en `TaskServiceImpl`, que comparten todas las reglas. La mayoría de las tareas son de una sola persona.

### 6. La fecha no se muestra en el perfil público

- **Decisión:** `birthDate` va en `UserDTO` (el propio perfil) y no en `PublicUserDTO`.
- **Motivo:** es un dato personal al que el resto de usuarios no tienen por qué acceder.
