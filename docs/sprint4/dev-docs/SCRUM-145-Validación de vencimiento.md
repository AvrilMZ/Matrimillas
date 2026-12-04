# Validación de vencimiento de tareas

El formulario de creación y edición de tareas valida la fecha de vencimiento junto con el resto de los campos. TanStack Form ejecutaba la validación al cambiar un campo, pero no al presionar enviar, por lo que un intento con datos inválidos podía no mostrar los errores. Ahora el formulario valida en ambos momentos, permite el intento de envío para que se muestren los mensajes y evita duplicar errores de campo y de formulario.

La fecha inicial se calcula con `todayInArgentina()` y se envía como `YYYY-MM-DD`, sin hora. Las reglas del formulario se definen en `TaskCreateScreen.tsx` con Zod; el backend conserva sus validaciones y sigue siendo la fuente de verdad.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `frontend/src/screens/` | `TaskCreateScreen.tsx` | Define el esquema Zod, los validadores `onChange`/`onSubmit`, `canSubmitWhenInvalid` y la fecha inicial. |
| `frontend/src/components/form-components/FormContainer/` | `FormContainer.tsx` | Muestra errores generales después del primer intento y solo si no hay errores de campo. |
| `frontend/src/components/form-components/InputFields/` | `InputFields.tsx` | Muestra errores de campo, `aria-invalid` y `aria-describedby`. |
| `frontend/src/config/` | `date.ts` | `todayInArgentina`, `parseLocalDate` y `formatDate`. |
| `frontend/src/components/TaskSubmissionForm/` | `TaskSubmissionForm.tsx` | Usa el mismo patrón de validación para entregas. |
| `frontend/src/components/TaskSubmitAppealForm/` | `TaskSubmitAppealForm.tsx` | Usa el mismo patrón de validación para apelaciones. |

## Problema

Al presionar submit con “Due Date” faltante, la página no informa de ninguna forma que el usuario debe setear el campo.

La corrección hace que el formulario valide también al enviar, muestre el error y no ejecute la mutación.

## Decisiones de diseño

### 1. Validar en `onChange` y en `onSubmit`

- **Contexto:** TanStack Form no ejecutaba `onChange` al enviar, por lo que un envío inválido podía no mostrar errores.
- **Decisión:** registrar el mismo esquema Zod en `onChange` y `onSubmit`.
- **Motivo:** mantener la validación inmediata y asegurar que el envío también muestre los errores.

### 2. Permitir el intento de envío con errores

- **Contexto:** deshabilitar el botón cuando el formulario es inválido oculta los mensajes y no explica qué falta.
- **Decisión:** usar `canSubmitWhenInvalid: true` y bloquear el guardado dentro del handler.
- **Motivo:** el usuario puede intentar enviar y recibir el detalle de los errores.

### 3. Errores generales después del primer intento

- **Contexto:** mostrar errores antes de que el usuario interactúe agrega ruido; mostrarlos junto a los errores de campo los duplica.
- **Decisión:** `FormContainer` solo muestra errores generales cuando `submissionAttempts > 0` y no hay errores de campo.
- **Motivo:** mantener el formulario limpio y evitar mensajes repetidos.

### 4. Fecha inicial en zona argentina

- **Contexto:** usar la fecha UTC puede inicializar el formulario con el día anterior o siguiente.
- **Decisión:** calcular el valor inicial con `todayInArgentina()` y tratarlo como fecha local sin hora.
- **Motivo:** mantener coherencia con el contrato de vencimiento de SCRUM-164.

No se agregaron pruebas automatizadas de interfaz para estos formularios; la verificación fue manual. Las validaciones del backend se mantienen sin cambios.
