# Perfil de usuario: actualización y eliminación
> **SCRUM-53** y **SCRUM-55**

Se puede acceder al perfil de usuario en `/profile` (`ProfileScreen`), donde se visualizan los datos obtenidos con `GET /user`. En esta página se pueden editar el nombre y email en `/profile/update` (`ProfileUpdateScreen`, que usa `PATCH /user`) o eliminar la cuenta (`DELETE /user`).

## Decisiones de diseño

### 1. El usuario se obtiene mediante el token

- **Contexto:** la edición de perfil y eliminación de cuenta se realizan sobre el usuario logueado. Nadie debe poder editar o borrar la cuenta de otra persona.
- **Decisión:** obtener el username (ID del usuario) con `Authentication` (del JWT de la autenticación).
- **Alternativas consideradas:**
    - **Recibir el username por URL (`/users/{username}`):** cualquiera podría ingresar la URL con un username ajeno al suyo.
- **Motivo de la decisión:** se protege la cuenta de cada usuario debido a la necesidad de autorización.

### 2. El username no es editable

- **Contexto:** al implementar la actualización de perfil había que definir los datos a actualizar.
- **Decisión:** solo se editan `displayName` y `email`, pero se expone el `username`.
- **Alternativas consideradas:**
    - **Permitir cambiar el username**.
- **Motivo de la decisión:** el username se utiliza como identificador de un usuario; modificarlo implicaría perder las referencias al usuario en cuestión.

### 3. Validaciones dentro del `Optional` en `UserUpdateDTO`

- **Contexto:** `UserUpdateDTO` usa `Optional<String>` para actualizar únicamente los campos del perfil deseados, es decir, no se deben enviar todos los campos si no se busca modificarlos. Las validaciones para estos campos (`@Size`, `@NotBlank` y `@Email`) se realizaban sobre el `Optional`, por lo que `PATCH /user` devolvía código de error 500.
- **Decisión:** poner las validaciones adentro del `Optional`, sobre el string.
- **Alternativas consideradas:**
    - **Usar `String` en vez de `Optional<String>`:** obligaría a mandar siempre todos los campos.
- **Motivo de la decisión:** no es esperable (ni práctico para el usuario) que un campo se vuelva a enviar por el formulario si no cambiará su valor.

### 4. Al eliminar se borran primero los refresh tokens

- **Contexto:** los refresh tokens guardan una referencia al usuario al que pertenece. Al borrar la cuenta, la misma no se puede recuperar, por lo que una vez borrada la cuenta, estos tokens ya no sirven.
- **Decisión:** primero se borran los refresh tokens del usuario y luego a la entidad usuario.
- **Alternativas consideradas:**
    - **Borrar el usuario directamente:** quedarían tokens en desuso en la base de datos.
- **Motivo de la decisión:** no quedan datos en desuso en la base.
