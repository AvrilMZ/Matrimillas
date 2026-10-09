# Casos de prueba — Backend

**Grupo:** 01 -
**Responsable de QA:** Sofía Alvarado Mudir -
**Última actualización:** 08/10/2026

Este documento es acumulativo: se amplía sprint a sprint a medida que se escriben
nuevos casos. Cada caso está implementado
por un test automatizado en el repositorio, cuyo nombre figura en la última columna.

**Estado:**
`OK` — el caso se ejecuta y pasa · `Bloqueado` — el caso está deshabilitado por un
bug reportado, y debe rehabilitarse cuando se corrija.

---

## SCRUM-44 — Registro de usuario

Implementados en `UserRestControllerTest`.

| Criterio de aceptación                                                                                      | Precondición                                       | Pasos                                                             | Resultado esperado                                                                           | Estado | Test                                       |
| ----------------------------------------------------------------------------------------------------------- | -------------------------------------------------- | ----------------------------------------------------------------- | -------------------------------------------------------------------------------------------- | ------ | ------------------------------------------ |
| "Al completar el registro correctamente, el sistema debe crear la cuenta y almacenar los datos del usuario" | No existe un usuario con ese username ni ese email | Enviar un registro con username, clave, nombre y email válidos    | 201 Created, con los tokens de sesión en la respuesta, de modo que el usuario queda logueado | OK     | `signUpCreatesUser`                        |
| "El sistema debe verificar que el username y email no estén registrados"                                    | Ya existe un usuario con ese username              | Enviar un registro con un username ya tomado                      | 409 Conflict, con tipo de problema `duplicate-entity`                                        | OK     | `signUpWithExistingUserReturnsConflict`    |
| "El sistema debe verificar que el username y email no estén registrados"                                    | Ya existe un usuario con ese email                 | Enviar un registro con un email ya tomado                         | 409 Conflict, con el mismo contrato que el username duplicado                                | OK     | `signUpWithExistingEmailReturnsConflict`   |
| "El sistema debe validar que todos los campos sean correctos"                                               | —                                                  | Enviar un registro con el username vacío                          | 400 Bad Request, con tipo de problema `validation-error`, sin alcanzar la lógica de negocio  | OK     | `signUpWithBlankUsernameReturnsBadRequest` |
| Sin criterio explícito. Trazado a las restricciones `@Size` y `@Pattern` de `UserCreateDTO.username`        | —                                                  | Enviar un registro con un username de menos de 5 caracteres       | 400 Bad Request, sin crear la cuenta                                                         | OK     | `signUpWithShortUsernameReturnsBadRequest` |
| Sin criterio explícito. Trazado a la restricción `@Pattern` de `UserCreateDTO.password`                     | —                                                  | Enviar un registro con una clave sin mayúscula, número ni símbolo | 400 Bad Request, sin crear la cuenta                                                         | OK     | `signUpWithWeakPasswordReturnsBadRequest`  |
| Sin criterio explícito. Trazado a la restricción `@Email` de `UserCreateDTO.email`                          | —                                                  | Enviar un registro con un email mal formado                       | 400 Bad Request, sin crear la cuenta                                                         | OK     | `signUpWithInvalidEmailReturnsBadRequest`  |

Implementados en `UserServiceTest`.

| Criterio de aceptación                                                                                      | Precondición                                       | Pasos                                          | Resultado esperado                                                  | Estado | Test                          |
| ----------------------------------------------------------------------------------------------------------- | -------------------------------------------------- | ---------------------------------------------- | ------------------------------------------------------------------- | ------ | ----------------------------- |
| "Al completar el registro correctamente, el sistema debe crear la cuenta y almacenar los datos del usuario" | No existe un usuario con ese username ni ese email | Registrar un usuario nuevo                     | Se devuelve la respuesta del registro y el usuario queda almacenado | OK     | `createUserSavesNewUser`      |
| "El sistema debe verificar que el username y email no estén registrados"                                    | Ya existe un usuario con ese username              | Registrar un usuario con un username ya tomado | La operación se rechaza como duplicado y no se almacena nada        | OK     | `createUserThatAlreadyExists` |
| "El sistema debe verificar que el username y email no estén registrados"                                    | Ya existe otro usuario con ese email               | Registrar un usuario con un email ya tomado    | La operación se rechaza como duplicado y no se almacena nada        | OK     | `createUserWithExistingEmail` |

---

## SCRUM-45 — Login de usuario

Implementados en `UserRestControllerTest`.

| Criterio de aceptación                                                                                      | Precondición                               | Pasos                                  | Resultado esperado                                                                                     | Estado | Test                                     |
| ----------------------------------------------------------------------------------------------------------- | ------------------------------------------ | -------------------------------------- | ------------------------------------------------------------------------------------------------------ | ------ | ---------------------------------------- |
| "Al ingresar las credenciales correctas... se debe obtener un token JWT de sesión y redirigir al dashboard" | Existe un usuario registrado y autenticado | Consultar los datos del usuario actual | 200 OK con los datos del usuario, resueltos a partir del token y no de ningún parámetro de la petición | OK     | `getCurrentUserReturnsAuthenticatedUser` |

Implementados en `UserServiceTest`.

| Criterio de aceptación                                                                                          | Precondición                                | Pasos                                               | Resultado esperado                                 | Estado | Test                                  |
| --------------------------------------------------------------------------------------------------------------- | ------------------------------------------- | --------------------------------------------------- | -------------------------------------------------- | ------ | ------------------------------------- |
| "Al ingresar las credenciales correctas y presionar 'iniciar sesión'... se debe obtener un token JWT de sesión" | El usuario existe y la clave es la correcta | Iniciar sesión                                      | Se devuelve un token de sesión                     | OK     | `loginUser`                           |
| "Al ingresar las credenciales erróneas se debe mostrar el mensaje 'Usuario o contraseña incorrectas'"           | El usuario existe pero la clave no coincide | Iniciar sesión con la clave equivocada              | La operación se rechaza y no se emite ningún token | OK     | `loginWithWrongPassword`              |
| "Al ingresar las credenciales erróneas se debe mostrar el mensaje 'Usuario o contraseña incorrectas'"           | No existe un usuario con ese username       | Iniciar sesión con un usuario inexistente           | La operación se rechaza y no se emite ningún token | OK     | `loginNonexistentUser`                |
| "Cada vez que el usuario accede a la app se debe refrescar la duración del token"                               | La cuenta fue eliminada                     | Resolver los datos de autenticación de ese username | El token de un usuario eliminado ya no da acceso   | OK     | `loadUserByUsernameOfNonexistentUser` |

---

## SCRUM-46 — Creación de grupo

Implementados en `GroupServiceTest`.

| Criterio de aceptación                                                                                                               | Precondición                                         | Pasos                                       | Resultado esperado                                                              | Estado | Test                                            |
| ------------------------------------------------------------------------------------------------------------------------------------ | ---------------------------------------------------- | ------------------------------------------- | ------------------------------------------------------------------------------- | ------ | ----------------------------------------------- |
| "El usuario debe poder ingresar un nombre de grupo" y "al confirmar, el sistema debe crear el grupo y vincularlo al usuario creador" | El usuario creador existe                            | Crear un grupo con un nombre válido         | El grupo queda almacenado bajo ese nombre y se devuelve                         | OK     | `createGroupStoresGroupWithGivenName`           |
| "Al confirmar la creación, el sistema debe crear el grupo y asociarlo al usuario creador"                                            | El usuario creador existe                            | Crear un grupo                              | El grupo almacenado registra quién lo creó                                      | OK     | `createGroupLinksGroupToItsCreator`             |
| "El usuario creador debe quedar registrado como administrador/anfitrion del grupo"                                                   | El usuario creador existe                            | Crear un grupo                              | Además del grupo se registra a su creador como miembro con rol ADMIN            | OK     | `createGroupRegistersCreatorAsAdmin`            |
| "Al confirmar la creación, el sistema debe crear el grupo y asociarlo al usuario creador"                                            | El username indicado no corresponde a ningún usuario | Crear un grupo como un usuario inexistente  | La operación falla y no se almacena nada                                        | OK     | `createGroupWithMissingUserFailsWithNotFound`   |
| "El usuario creador debe quedar registrado como administrador/anfitrion del grupo"                                                   | El grupo existe y tiene miembros                     | Listar los miembros del grupo               | Se expone el username y el rol de cada miembro                                  | OK     | `getMembersReturnsMembersWithTheirRole`         |
| "Al confirmar la creación, el sistema debe crear el grupo y asociarlo al usuario creador"                                            | El grupo no existe                                   | Listar los miembros de un grupo inexistente | La operación falla, en lugar de devolver una lista vacía                        | OK     | `getMembersOfMissingGroupFailsWithNotFound`     |
| "Debe existir una opción 'crear grupo' dentro de la aplicación"                                                                      | Existen varios grupos                                | Buscar grupos sin filtro de nombre          | Se listan todos los grupos, porque el servicio usa un término de búsqueda vacío | OK     | `getGroupsWithoutFilterReturnsEveryGroup`       |
| "Debe existir una opción 'crear grupo' dentro de la aplicación"                                                                      | El grupo no existe                                   | Consultar un grupo por id                   | Se informa como ausente en lugar de fallar                                      | OK     | `getGroupByIdReturnsEmptyWhenGroupDoesNotExist` |

Implementados en `GroupRestControllerTest`.

| Criterio de aceptación                                                                    | Precondición                     | Pasos                                                    | Resultado esperado                                                          | Estado | Test                                        |
| ----------------------------------------------------------------------------------------- | -------------------------------- | -------------------------------------------------------- | --------------------------------------------------------------------------- | ------ | ------------------------------------------- |
| "Al confirmar la creación, el sistema debe crear el grupo y asociarlo al usuario creador" | Usuario autenticado              | Enviar una creación de grupo válida                      | 201 Created con el grupo en el cuerpo, y el dueño es el usuario autenticado | OK     | `createGroupReturnsCreated`                 |
| "El sistema debe validar que el nombre del grupo sea obligatorio"                         | —                                | Enviar una creación con el nombre en blanco              | 400 Bad Request, sin alcanzar el servicio                                   | OK     | `createGroupWithBlankNameReturnsBadRequest` |
| "El sistema debe validar que el nombre del grupo sea obligatorio"                         | —                                | Enviar una creación sin el campo nombre                  | 400 Bad Request                                                             | OK     | `createGroupWithoutNameReturnsBadRequest`   |
| "Al confirmar la creación, el sistema debe crear el grupo y asociarlo al usuario creador" | Usuario autenticado              | Enviar una creación incluyendo otro creador en el cuerpo | El creador se toma de la autenticación, nunca del cuerpo de la petición     | OK     | `createGroupUsesAuthenticatedUserAsCreator` |
| Sin criterio explícito                                                                    | Existen grupos                   | Consultar la lista de grupos                             | 200 OK con un arreglo JSON                                                  | OK     | `getGroupsReturnsOk`                        |
| Sin criterio explícito                                                                    | El grupo existe                  | Consultar un grupo por id                                | 200 OK con el grupo                                                         | OK     | `getGroupByIdReturnsOk`                     |
| Sin criterio explícito                                                                    | El grupo no existe               | Consultar un grupo por id                                | 404 Not Found, no un cuerpo vacío                                           | OK     | `getMissingGroupByIdReturnsNotFound`        |
| "El usuario creador debe quedar registrado como administrador/anfitrion del grupo"        | El grupo existe y tiene miembros | Consultar los miembros del grupo                         | 200 OK con el username y el rol de cada miembro                             | OK     | `getMembersReturnsOk`                       |
| "El usuario creador debe quedar registrado como administrador/anfitrion del grupo"        | El grupo no existe               | Consultar los miembros de un grupo inexistente           | 404 Not Found                                                               | OK     | `getMembersOfMissingGroupReturnsNotFound`   |

---

## SCRUM-48 — Creación de actividad

Implementados en `ActivityServiceTest`.

| Criterio de aceptación                                                                                           | Precondición                                    | Pasos                                | Resultado esperado                                                                      | Estado | Test                                                  |
| ---------------------------------------------------------------------------------------------------------------- | ----------------------------------------------- | ------------------------------------ | --------------------------------------------------------------------------------------- | ------ | ----------------------------------------------------- |
| "El usuario debe poder ingresar un nombre, opcionalmente una descripcion, y una fecha limite para la actividad"  | El grupo y el usuario existen                   | Crear una actividad sin descripción  | La actividad se crea correctamente                                                      | OK     | `activityCanBeCreatedWithoutDescription`              |
| "El usuario debe poder ingresar un nombre, opcionalmente una descripcion, y una fecha limite para la actividad"  | El grupo y el usuario existen                   | Crear una actividad sin fecha límite | La actividad se crea correctamente                                                      | OK     | `activityCanBeCreatedWithoutDeadline`                 |
| "Cualquier usuaio del grupo debe poder crear actividades"                                                        | El usuario es miembro del grupo pero no lo creó | Crear una actividad                  | La actividad se crea igual que si la creara el administrador                            | OK     | `groupMemberCanCreateActivity`                        |
| "El estado de la actividad debe actualizarse y ser visible para los demás miembros del grupo"                    | El grupo y el usuario existen                   | Crear una actividad nueva            | Nace con estado ACTIVE y no queda marcada como predefinida, porque no vino del catálogo | OK     | `newActivityStartsAsActiveAndNotPredefined`           |
| "Al confirmar la creación, la actividad se debe persistir en la base de datos quedar publicada dentro del grupo" | El grupo y el usuario existen                   | Crear una actividad                  | La actividad almacenada queda vinculada al grupo correcto y al usuario que la creó      | OK     | `createdActivityIsLinkedToGroupAndCreator`            |
| "El estado de la actividad debe actualizarse y ser visible para los demás miembros del grupo"                    | El grupo tiene actividades almacenadas          | Listar las actividades del grupo     | Se exponen como DTOs, con los campos que los demás miembros necesitan ver               | OK     | `listByGroupReturnsGroupActivities`                   |
| "El estado de la actividad debe actualizarse y ser visible para los demás miembros del grupo"                    | El grupo no tiene actividades                   | Listar las actividades del grupo     | Se devuelve una lista vacía, no null                                                    | OK     | `listByGroupReturnsEmptyListWhenGroupHasNoActivities` |

Implementados en `ActivityRestControllerTest`.

| Criterio de aceptación                                                                                                                                                        | Precondición                            | Pasos                                                 | Resultado esperado                                                             | Estado | Test                                               |
| ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------- | ----------------------------------------------------- | ------------------------------------------------------------------------------ | ------ | -------------------------------------------------- |
| "Al confirmar la creación, la actividad se debe persistir en la base de datos quedar publicada dentro del grupo"                                                              | Usuario autenticado y miembro del grupo | Enviar una creación de actividad válida               | 201 Created con la actividad creada en el cuerpo                               | OK     | `createActivityReturnsCreated`                     |
| "El usuario debe poder ingresar un nombre, opcionalmente una descripcion, y una fecha limite para la actividad"                                                               | Usuario autenticado                     | Enviar una creación con el nombre únicamente          | 201 Created, porque sólo el nombre es obligatorio                              | OK     | `createActivityWithOnlyNameReturnsCreated`         |
| "El usuario debe poder ingresar un nombre, opcionalmente una descripcion, y una fecha limite para la actividad"                                                               | —                                       | Enviar una creación con el nombre en blanco           | 400 Bad Request, sin alcanzar el servicio                                      | OK     | `createActivityWithBlankNameReturnsBadRequest`     |
| "El usuario debe poder ingresar un nombre, opcionalmente una descripcion, y una fecha limite para la actividad"                                                               | —                                       | Enviar una creación sin el campo nombre               | 400 Bad Request                                                                | OK     | `createActivityWithoutNameReturnsBadRequest`       |
| Sin criterio explícito. Trazado a la restricción `@FutureOrPresent` de `ActivityCreateDTO.deadline`. Conviene confirmarlo con el PO, porque la regla sólo existe en el código | —                                       | Enviar una creación con una fecha límite en el pasado | 400 Bad Request                                                                | OK     | `createActivityWithPastDeadlineReturnsBadRequest`  |
| Sin criterio explícito. Trazado a `GlobalControllerExceptionHandler.handleHttpMessageNotReadable`                                                                             | —                                       | Enviar una creación con el cuerpo JSON mal formado    | 400 Bad Request, en lugar de fallar con un 500                                 | OK     | `createActivityWithMalformedBodyReturnsBadRequest` |
| "El estado de la actividad debe actualizarse y ser visible para los demás miembros del grupo"                                                                                 | El grupo tiene actividades              | Consultar la lista de actividades del grupo           | 200 OK con un arreglo JSON con los campos que los demás miembros necesitan ver | OK     | `listGroupActivitiesReturnsOk`                     |

---

## SCRUM-50 — Invitación al grupo

Implementados en `GroupServiceTest`.

| Criterio de aceptación                                                                 | Precondición                                                          | Pasos                                    | Resultado esperado                                        | Estado | Test                                        |
| -------------------------------------------------------------------------------------- | --------------------------------------------------------------------- | ---------------------------------------- | --------------------------------------------------------- | ------ | ------------------------------------------- |
| "El sistema debe enviar un link de invitación por mail al usuario seleccionado"        | El invitante es administrador y el invitado existe pero no es miembro | Invitar al usuario                       | Se dispara la creación de la invitación                   | OK     | `adminCanInviteUserOutsideTheGroup`         |
| "Sólo el administrador del grupo puede invitar miembros"                               | El invitante es miembro pero sin rol ADMIN                            | Intentar invitar a alguien               | La operación se rechaza y no se crea ninguna invitación   | OK     | `regularMemberCannotInvite`                 |
| "Sólo el administrador del grupo puede invitar miembros"                               | El invitante no pertenece al grupo                                    | Intentar invitar a alguien               | La operación se rechaza                                   | OK     | `userOutsideTheGroupCannotInvite`           |
| "El sistema debe verificar que el usuario invitado exista"                             | El username o email indicado no corresponde a ningún usuario          | Invitar a un usuario desconocido         | La operación se rechaza y no se crea ninguna invitación   | OK     | `invitingUnknownUserIsRejected`             |
| "El sistema debe verificar que el usuario invitado no pertenezca previamente al grupo" | El invitado ya es miembro del grupo                                   | Invitarlo de nuevo                       | La operación se rechaza como conflicto                    | OK     | `invitingExistingMemberIsRejected`          |
| "Debe existir una opción 'invitar miembro' dentro del grupo"                           | El grupo no existe                                                    | Invitar a alguien a un grupo inexistente | La operación falla antes de cualquier chequeo de permisos | OK     | `invitingIntoMissingGroupFailsWithNotFound` |

Implementados en `GroupRestControllerTest`.

| Criterio de aceptación                                                                                           | Precondición                                  | Pasos                                                         | Resultado esperado                                                                          | Estado | Test                                               |
| ---------------------------------------------------------------------------------------------------------------- | --------------------------------------------- | ------------------------------------------------------------- | ------------------------------------------------------------------------------------------- | ------ | -------------------------------------------------- |
| "El sistema debe enviar un link de invitación por mail al usuario seleccionado"                                  | Usuario autenticado y administrador del grupo | Enviar una invitación válida                                  | 202 Accepted, emitida en nombre del usuario autenticado                                     | OK     | `inviteMemberReturnsAccepted`                      |
| "El administrador debe poder ingresar el username o email del familiar que desea invitar"                        | Usuario autenticado                           | Enviar una invitación con el identificador vacío              | 400 Bad Request, sin intentar la invitación                                                 | OK     | `inviteMemberWithEmptyIdentifierReturnsBadRequest` |
| "Sólo el administrador del grupo puede invitar miembros"                                                         | El invitante es miembro pero sin rol ADMIN    | Enviar una invitación                                         | 403 Forbidden                                                                               | OK     | `inviteMemberWithoutPermissionReturnsForbidden`    |
| "Debe existir una opción 'invitar miembro' dentro del grupo"                                                     | El grupo no existe                            | Enviar una invitación a un grupo inexistente                  | 404 Not Found                                                                               | OK     | `inviteIntoMissingGroupReturnsNotFound`            |
| "El usuario invitado al acceder al link debe visualizar un popup con el nombre del grupo y la opción de aceptar" | Existe una invitación vigente                 | Consultar los detalles de la invitación sin estar autenticado | 200 OK: el endpoint es público, porque el invitado abre el link del mail antes de loguearse | OK     | `getInvitationDetailsIsPublic`                     |

Implementados en `GroupInvitationServiceTest`.

| Criterio de aceptación                                                                                           | Precondición                                                    | Pasos                                                         | Resultado esperado                                                                                                           | Estado | Test                                             |
| ---------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------- | ------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------- | ------ | ------------------------------------------------ |
| "El sistema debe enviar un link de invitación por mail al usuario seleccionado"                                  | Existe un grupo y un usuario a invitar que no es miembro        | Crear la invitación                                           | Se envía un mail al usuario invitado, nombrando el grupo al que pertenece la invitación                                      | OK     | `createInviteMailsTheInvitedUser`                |
| "El usuario invitado al acceder al link debe visualizar un popup con el nombre del grupo y la opción de aceptar" | Existe una invitación pendiente y vigente                       | Consultar los detalles de la invitación con el token del link | Se devuelve el nombre del grupo y el usuario que invitó, que es lo que el popup necesita mostrar                             | OK     | `getInvitationDetailsReturnsGroupNameAndInviter` |
| "Al aceptar la invitación, el usuario debe incorporarse automáticamente al grupo"                                | Existe una invitación pendiente dirigida al usuario autenticado | Aceptar la invitación                                         | El usuario queda incorporado al grupo y la invitación queda marcada como usada, de modo que el mismo link no sirve dos veces | OK     | `acceptInvitationAddsTheUserToTheGroup`          |
| "El sistema debe verificar que el usuario invitado exista y que no pertenezca previamente al grupo"              | El usuario ya es miembro del grupo                              | Aceptar una invitación al mismo grupo                         | 409 Conflict, sin duplicar la membresía                                                                                      | OK     | `acceptInvitationWhenAlreadyAMemberIsRejected`   |

---

## SCRUM-52 — Catálogo de actividades predefinidas

Implementados en `ActivityServiceTest`.

| Criterio de aceptación                                                            | Precondición           | Pasos                           | Resultado esperado                                                                       | Estado | Test                                      |
| --------------------------------------------------------------------------------- | ---------------------- | ------------------------------- | ---------------------------------------------------------------------------------------- | ------ | ----------------------------------------- |
| "Las actividades del catálogo deben mostrar al menos un nombre y una descripción" | —                      | Consultar el catálogo           | Cada actividad predefinida expone nombre y descripción, y queda marcada como predefinida | OK     | `catalogActivitiesHaveNameAndDescription` |
| "Debe existir un catálogo de actividades predefinidas disponible en el grupo"     | Se crea un grupo nuevo | Sembrar el catálogo en el grupo | Se almacena una actividad por cada entrada del catálogo                                  | OK     | `catalogStoresOneActivityPerEntry`        |

Implementados en `ActivityRestControllerTest`.

| Criterio de aceptación                                                        | Precondición        | Pasos                              | Resultado esperado                      | Estado | Test                  |
| ----------------------------------------------------------------------------- | ------------------- | ---------------------------------- | --------------------------------------- | ------ | --------------------- |
| "Debe existir un catálogo de actividades predefinidas disponible en el grupo" | Usuario autenticado | Consultar el endpoint del catálogo | 200 OK con las actividades predefinidas | OK     | `getCatalogReturnsOk` |

---

## SCRUM-53 — Eliminación de usuario

Implementados en `UserRestControllerTest`.

| Criterio de aceptación                                                                                | Precondición                                                                                | Pasos                                                | Resultado esperado                                   | Estado | Test                                              |
| ----------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------- | ---------------------------------------------------- | ---------------------------------------------------- | ------ | ------------------------------------------------- |
| "Una vez eliminada la cuenta no será posible acceder con las credenciales sin registrarse nuevamente" | La cuenta fue eliminada, pero el token emitido antes sigue siendo criptográficamente válido | Consultar los datos del usuario actual con ese token | 404 Not Found, en lugar de devolver un usuario vacío | OK     | `getCurrentUserThatNoLongerExistsReturnsNotFound` |

Implementados en `UserServiceTest`.

| Criterio de aceptación                                                                                        | Precondición                                | Pasos              | Resultado esperado                                                                       | Estado | Test                              |
| ------------------------------------------------------------------------------------------------------------- | ------------------------------------------- | ------------------ | ---------------------------------------------------------------------------------------- | ------ | --------------------------------- |
| "Cuando el usuario confirma la acción se deben eliminar los datos personales del usuario de la base de datos" | La cuenta existe                            | Eliminar la cuenta | El usuario queda eliminado                                                               | OK     | `deleteUserRemovesTheAccount`     |
| "Una vez eliminada la cuenta no será posible acceder con las credenciales sin registrarse nuevamente"         | La cuenta existe y tiene una sesión abierta | Eliminar la cuenta | También se eliminan sus refresh tokens, de modo que la sesión abierta no puede renovarse | OK     | `deleteUserDropsItsRefreshTokens` |
| "Cuando el usuario confirma la acción se deben eliminar los datos personales del usuario de la base de datos" | La cuenta no existe                         | Eliminar la cuenta | La operación falla y no elimina nada                                                     | OK     | `deleteNonexistentUserFails`      |

---

## SCRUM-55 — Actualización de perfil

Implementados en `UserRestControllerTest`.

| Criterio de aceptación                                                                                               | Precondición                      | Pasos                                                                     | Resultado esperado                                                                                | Estado               | Test                                             |
| -------------------------------------------------------------------------------------------------------------------- | --------------------------------- | ------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------- | -------------------- | ------------------------------------------------ |
| "Al guardar los cambios, el sistema debe actualizar la información del usuario en la base de datos"                  | Usuario autenticado               | Enviar una actualización con un nombre para mostrar válido                | 204 No Content, y el cambio se aplica al usuario autenticado, nunca a uno nombrado en la petición | Bloqueado — SCRUM-90 | `updateCurrentUserReturnsNoContent`              |
| "Los nuevos datos deben ser validados"                                                                               | Existe otro usuario con ese email | Enviar una actualización tomando un email que ya pertenece a otra persona | 409 Conflict, con tipo de problema `duplicate-entity`                                             | Bloqueado — SCRUM-90 | `updateCurrentUserWithTakenEmailReturnsConflict` |
| Sin criterio explícito sobre autenticación. Trazado al parámetro `Authentication` de `UserRestController.updateUser` | Sin sesión iniciada               | Enviar una actualización de perfil sin credenciales                       | 401 Unauthorized, sin que la petición alcance el servicio                                         | Bloqueado — SCRUM-91 | `updateUserWithoutAuthenticationIsRejected`      |

Implementados en `UserServiceTest`.

| Criterio de aceptación                                                                              | Precondición                      | Pasos                                                           | Resultado esperado                            | Estado | Test                                         |
| --------------------------------------------------------------------------------------------------- | --------------------------------- | --------------------------------------------------------------- | --------------------------------------------- | ------ | -------------------------------------------- |
| "Al guardar los cambios, el sistema debe actualizar la información del usuario en la base de datos" | La cuenta existe                  | Actualizar el nombre para mostrar                               | El nuevo valor queda almacenado               | OK     | `updateUserChangesDisplayName`               |
| "Al guardar los cambios, el sistema debe actualizar la información del usuario en la base de datos" | La cuenta existe                  | Actualizar el email                                             | El nuevo valor queda almacenado               | OK     | `updateUserChangesEmail`                     |
| "Los nuevos datos deben ser validados"                                                              | Existe otro usuario con ese email | Actualizar el email tomando uno que ya pertenece a otra persona | La operación se rechaza y no se almacena nada | OK     | `updateUserWithEmailTakenByAnotherUserFails` |
| "Al guardar los cambios, el sistema debe actualizar la información del usuario en la base de datos" | La cuenta no existe               | Actualizar el perfil                                            | La operación falla y no almacena nada         | OK     | `updateNonexistentUserFails`                 |

---

## SCRUM-56 — Eliminación de actividad

Implementados en `ActivityServiceTest`.

| Criterio de aceptación                                                                                 | Precondición                                                              | Pasos                                   | Resultado esperado                                                                     | Estado | Test                                           |
| ------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------- | --------------------------------------- | -------------------------------------------------------------------------------------- | ------ | ---------------------------------------------- |
| "Una actividad completada no puede ser eliminada, ni por su creador ni por el administrador del grupo" | La actividad está en estado COMPLETED                                     | Su creador intenta eliminarla           | La operación se rechaza y la actividad permanece                                       | OK     | `deleteCompletedActivityFailsAndKeepsActivity` |
| "Una actividad completada no puede ser eliminada, ni por su creador ni por el administrador del grupo" | La actividad está en estado COMPLETED                                     | El creador del grupo intenta eliminarla | La operación se rechaza: ser administrador no alcanza, el chequeo de estado va primero | OK     | `deleteCompletedActivityByGroupCreatorFails`   |
| "Solo el administrador del grupo o el usuario que creó la actividad debe poder eliminarla"             | El usuario es miembro del grupo, pero no creó ni el grupo ni la actividad | Intentar eliminar la actividad          | La operación se rechaza                                                                | OK     | `randomGroupMemberCannotDeleteActivity`        |
| "Solo el administrador del grupo o el usuario que creó la actividad debe poder eliminarla"             | La actividad fue creada por otro miembro                                  | El creador del grupo la elimina         | La eliminación se concreta                                                             | OK     | `groupCreatorCanDeleteActivity`                |
| "Solo el administrador del grupo o el usuario que creó la actividad debe poder eliminarla"             | La actividad fue creada por el propio usuario                             | El creador de la actividad la elimina   | La eliminación se concreta                                                             | OK     | `activityCreatorCanDeleteOwnActivity`          |

Implementados en `ActivityRestControllerTest`.

| Criterio de aceptación                                                                                 | Precondición                                   | Pasos                 | Resultado esperado                                              | Estado | Test                                              |
| ------------------------------------------------------------------------------------------------------ | ---------------------------------------------- | --------------------- | --------------------------------------------------------------- | ------ | ------------------------------------------------- |
| "Una vez eliminada, la actividad no debe aparecer en el listado de actividades del grupo"              | La actividad existe y el usuario tiene permiso | Eliminar la actividad | 204 No Content, y la petición se reenvía al servicio            | OK     | `deleteActivityReturnsNoContent`                  |
| "Los miembros del grupo no deben poder acceder ni modificar una actividad eliminada"                   | La actividad no existe                         | Eliminar la actividad | 404 Not Found                                                   | OK     | `deleteMissingActivityReturnsNotFound`            |
| "Solo el administrador del grupo o el usuario que creó la actividad debe poder eliminarla"             | El usuario no tiene permiso sobre la actividad | Intentar eliminarla   | 403 Forbidden                                                   | OK     | `deleteActivityWithoutPermissionReturnsForbidden` |
| "Una actividad completada no puede ser eliminada, ni por su creador ni por el administrador del grupo" | La actividad está en estado COMPLETED          | Intentar eliminarla   | 409 Conflict, porque es un conflicto de estado y no de permisos | OK     | `deleteCompletedActivityReturnsConflict`          |
