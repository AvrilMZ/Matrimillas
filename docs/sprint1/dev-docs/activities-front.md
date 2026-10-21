# Actividades del grupo (frontend)
> **SCRUM-48**, **SCRUM-52** y **SCRUM-56**

Las actividades se ven en la página del grupo (`/groups/:id`, `GroupScreen`). Ahí se puede crear una nueva actividad, ya sea obtenida del catálogo de actividades predefinidas, o bien una actividad completamente nueva. También se puede eliminar una tarea ya existente con popup de confirmación.

## Decisiones de diseño

### 1. Crear actividad en una pantalla nueva

- **Contexto:** al crear una actividad se debe poder visualizar el catálogo completo de actividades predefinidas y el formulario de creación.
- **Decisión:** crear una pantalla propia para la creación de una nueva tarea. Al crear, vuelve a la página del grupo.
- **Alternativas consideradas:**
    - **Pop-Up dentro de `GroupScreen`**.
- **Motivo de la decisión:** resultó más práctico tener una pantalla únicamente para crear una tarea.

### 2. Confirmación de eliminación con `<dialog>`

- **Contexto:** para eliminar una tarea se espera un pop-up de confirmación.
- **Decisión:** usar el elemento `<dialog>`, abierto con `showModal()`. Cada `ActivityItem` tiene su propio botón, su pop-up y su `useDelete`.
- **Alternativas consideradas:**
    - **Un solo pop-up para toda la lista:** se tendría que guardar en un estado cuál actividad se eligió.
- **Motivo de la decisión:** `<dialog>` incluye fondo oscurecido, bloqueo y cierre, y al tener un pop-up por actividad no hace falta recordar cuál se eligió.

### 3. La lista de actividades del grupo se actualiza invalidando la consulta

- **Contexto:** al eliminar una actividad, la misma se borra del backend pero la lista ya estaba cargada por React Query, por lo que se debe notificar el cambio.
- **Decisión:** en el `onSuccess` del `useDelete` utilizar `queryClient.invalidateQueries({ queryKey: getListByGroupQueryKey(groupId) })`.
- **Alternativas consideradas:**
    - **`window.location.reload()`:** se vuelven a pedir todos los datos.
- **Motivo de la decisión:** sólo se vuelve a pedir la lista cuando hubo una eliminación.
