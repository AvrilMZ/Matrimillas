# Creación de grupos e invitaciones

## Creación de grupo

La creación comienza en `GroupRestController`, mediante `POST /groups`. El controlador recibe un `GroupCreateDTO`, cuya validación exige que el nombre no esté vacío, y obtiene el username desde `Authentication`. Luego delega la operación en `GroupService.createGroup`: este busca al usuario con `UserService`, recorta el nombre, persiste el `Group` mediante `GroupRepository` y registra al creador como miembro `ADMIN` mediante `GroupMemberRepository`. Finalmente, devuelve un `GroupDTO` y la API responde `201 Created`.

## Invitación al grupo

La solicitud de invitación llega a `GroupRestController` mediante `POST /groups/{groupId}/invitations`, con un `InvitationRequestDTO` que contiene el username o email del destinatario. El controlador obtiene el username del invitador desde `Authentication` y delega en `GroupService.inviteMember`, donde se comprueba que el grupo exista, que el invitador sea miembro `ADMIN`, que el destinatario exista y que todavía no pertenezca al grupo.

Si esas validaciones pasan, `GroupService` delega la creación en `GroupInvitationService`. Allí se comprueba que no haya otra invitación pendiente para ese usuario y grupo, se genera un token aleatorio, se guarda su hash junto con la fecha de vencimiento y se solicita el envío del correo a `InvitationMailService`. Este último construye el enlace con `app.frontend-url` y lo envía mediante SMTP; en Docker local, el servidor SMTP es Mailpit.

Cuando el destinatario abre el enlace, `GET /groups/invitations/{token}` devuelve los datos que la interfaz puede mostrar, como el nombre del grupo y quién invitó. Para aceptarlo, el usuario autenticado realiza `POST /groups/invitations/{token}/accept`; `GroupInvitationService` verifica el token, su vigencia y que corresponda al usuario autenticado. Si la invitación es válida, crea la membresía con rol `MEMBER` y la marca como aceptada. La API provee los datos y la operación de aceptación; estos endpoints por sí solos no implican que el popup visual esté implementado.

### Protocolo de correo

El backend envía el correo mediante SMTP, a través de `JavaMailSender`. En el entorno Docker local, se conecta al servicio `mailpit` en el puerto `1025`; Mailpit captura los mensajes para desarrollo, en lugar de entregarlos a un servidor de correo externo (interfaz web de Mailpit [http://localhost:8025](http://localhost:8025)).

- `app.frontend-url`: URL base con la que se arma el enlace enviado por correo.
- `app.mail.from`: dirección remitente.
- `app.invitation.expiration`: duración de la invitación; por defecto `PT168H`.

## Organización de archivos

| Ubicación | Archivos | Propósito |
| --- | --- | --- |
| `model/group/` | `Group.java`, `GroupMember.java`, `GroupRole.java` | Modelo de dominio y persistencia: grupo, membresía y roles `ADMIN`/`MEMBER`. |
| `model/group/` | `GroupRepository.java`, `GroupMemberRepository.java` | Consultas y persistencia de grupos y membresías. |
| `model/group/` | `GroupService.java` | Casos de uso: crear y buscar grupos, listar miembros y validar permisos y condiciones antes de invitar. |
| `model/group/` | `GroupNotFoundException.java` | Error de dominio cuando no se encuentra el grupo solicitado. |
| `model/group/` | `InvitationRequestDTO.java` | Entrada para invitar a una persona mediante username o email (`identifier`). |
| `model/group/invitation/` | `GroupInvitation.java`, `GroupInvitationRepository.java` | Entidad, estado y consultas de invitaciones, incluida la búsqueda con bloqueo para aceptar. |
| `model/group/invitation/` | `GroupInvitationService.java` | Generación y validación de tokens, consulta y aceptación de invitaciones, y alta del nuevo miembro. |
| `model/group/invitation/` | `InvitationMailService.java` | Construcción y envío del correo con el enlace de invitación. |
| `model/group/invitation/` | `InvitationDetailsDTO.java` | Datos que devuelve el enlace para mostrar el nombre del grupo y quién invitó. |
| `schemas/group/` | `GroupCreateDTO.java`, `GroupDTO.java`, `GroupMemberDTO.java`, `GroupSearchDTO.java` | Contratos de entrada y salida para crear, consultar y listar grupos y miembros. |
| `controllers/` | `GroupRestController.java` | Rutas HTTP `/groups`, validación de entradas y delegación de operaciones a los servicios. |
| `config/security/` | `SecurityConfig.java` | Reglas generales de acceso: las rutas de invitaciones `GET` son públicas y las demás rutas de grupos requieren autenticación. |

`GroupService` coordina la autorización y las validaciones del caso de uso, y delega la creación de la invitación a `GroupInvitationService`.

## Criterios de aceptación

| Criterio | Backend                                                                                             |
| --- |-----------------------------------------------------------------------------------------------------|
| Ingresar y validar un nombre obligatorio | `GroupCreateDTO` valida el nombre y `GroupService` lo recorta antes de persistirlo.                 |
| Crear el grupo y asociarlo al creador | `GroupService.createGroup` usa el usuario autenticado y lo guarda como creador.                     |
| Registrar al creador como administrador/anfitrión | Se persiste una membresía `GroupMember` con rol `ADMIN`.                                            |
| Solo el administrador puede invitar | `GroupService.inviteMember` comprueba la membresía y el rol.                                        |
| Ingresar username o email | El endpoint recibe `identifier` y busca al usuario correspondiente.                                 |
| Verificar que el invitado exista y no sea miembro | `GroupService` valida ambos casos antes de crear la invitación.                                     |
| Enviar un enlace por correo | `GroupInvitationService` crea el token y delega el envío a `InvitationMailService`.                 |
| Mostrar nombre del grupo al abrir el enlace | El endpoint de detalles devuelve `groupName` e `inviterUsername` para que la interfaz los presente. |
| Aceptar e incorporar al invitado | La aceptación valida destinatario y estado, y crea la membresía como `MEMBER`.                      |

## API

| Método y ruta | Autenticación | Comportamiento                                                                                                                         | Errores |
| --- | --- |----------------------------------------------------------------------------------------------------------------------------------------| --- |
| `GET /groups` | Requiere JWT. | Lista grupos. Acepta el parámetro opcional `name` para filtrar por nombre sin distinguir mayúsculas y minúsculas. <br/>Responde `200`. | `401 Unauthorized`: no se envió un JWT válido. |
| `POST /groups` | Requiere JWT; el usuario autenticado queda como creador y `ADMIN`. | Recibe `{"name":"..."}`, crea el grupo y devuelve sus datos. <br/>Responde `201`.                                                           | `400 Bad Request`: el nombre falta o está vacío.<br/>`401 Unauthorized`: no se envió un JWT válido. |
| `GET /groups/{id}` | Requiere JWT. | Devuelve el grupo indicado. <br/>Responde `200`.                                                                                            | `401 Unauthorized`: no se envió un JWT válido. <br/>`404 Not Found`: no existe un grupo con ese ID. |
| `GET /groups/{id}/members` | Requiere JWT. | Devuelve los miembros del grupo y sus roles. <br/>Responde `200`.                                                                           | `401 Unauthorized`: no se envió un JWT válido. <br/>`404 Not Found`: no existe un grupo con ese ID. |
| `POST /groups/{groupId}/invitations` | Requiere JWT; solo puede invitar un administrador del grupo. | Recibe `{"identifier":"username o email"}` y envía una invitación. <br/>Responde `202`.                                                     | `400 Bad Request`: `identifier` falta o está vacío. <br/>`401 Unauthorized`: no se envió un JWT válido. <br/>`403 Forbidden`: el usuario no es administrador del grupo. <br/>`404 Not Found`: el grupo no existe o no se encontró un usuario con ese username o email. <br/>`409 Conflict`: el destinatario ya pertenece al grupo o ya tiene una invitación pendiente para ese grupo. |
| `GET /groups/invitations/{token}` | No requiere autenticación. | Devuelve el nombre del grupo y el username de quien invitó.                                                                            | `404 Not Found`: el token no corresponde a una invitación existente. <br/>`410 Gone`: la invitación venció o ya fue aceptada. |
| `POST /groups/invitations/{token}/accept` | Requiere JWT; el usuario autenticado debe ser el destinatario de la invitación. | Acepta la invitación y agrega al usuario al grupo como `MEMBER`. <br/>Responde `204`.                                                       | `401 Unauthorized`: no se envió un JWT válido. <br/>`403 Forbidden`: la invitación está dirigida a otro usuario. <br/>`404 Not Found`: el token no corresponde a una invitación existente. <br/>`409 Conflict`: el usuario ya pertenece al grupo. <br/>`410 Gone`: la invitación venció o ya fue aceptada. |

## Decisiones de diseño

### 1. El creador también es un administrador

- **Contexto:** al crear un grupo hay que conservar quién lo creó y permitirle administrarlo e invitar personas.
- **Decisión:** guardar el username del creador en `Group` y crear una membresía `GroupMember` con rol `ADMIN`.
- **Alternativas consideradas:**
    - **Guardar solo el creador en `Group`:** identificaría quién creó el grupo, pero no permitiría tratarlo como miembro mediante el mismo modelo usado para los demás integrantes ni asignarle un rol de forma uniforme.
- **Motivo de la decisión:** se conservan explícitamente la autoría y la membresía administrativa, cada una con su propósito.

### 2. La membresía es una entidad separada

- **Contexto:** cada usuario pertenece a un grupo con un rol, y la relación debe poder consultarse y validarse.
- **Decisión:** representar cada relación grupo-usuario con `GroupMember`, incluyendo el rol y una restricción única por grupo y username.
- **Alternativas consideradas:**
    - **Guardar una lista de usuarios en `Group`:** complicaría consultar y modificar integrantes individualmente, y no ofrecería un lugar natural para guardar el rol de cada uno.
- **Motivo de la decisión:** la membresía tiene datos y reglas propios; modelarla como entidad permite expresarlos y evitar duplicados en la base de datos.

### 3. El flujo de invitaciones tiene un servicio propio

- **Contexto:** invitar incluye generar y validar tokens, establecer vencimientos, enviar correos y procesar aceptaciones.
- **Decisión:** separar el ciclo de vida de las invitaciones en `GroupInvitationService` y mantener en `GroupService` las validaciones relacionadas con el grupo, como comprobar el rol del invitador.
- **Alternativas consideradas:**
    - **Implementar todo en `GroupService`:** acumularía responsabilidades diferentes en un servicio y haría más difícil mantener y probar por separado las reglas de invitación.
    - **Colocar la lógica en `GroupRestController`:** mezclaría el protocolo HTTP con las reglas de dominio y dificultaría reutilizar o probar el flujo sin levantar la capa web.
- **Motivo de la decisión:** cada servicio mantiene un ámbito claro: el grupo decide si se puede invitar; el servicio de invitaciones administra el ciclo de vida del enlace.

### 4. El token es aleatorio y se persiste solo su hash

- **Contexto:** el enlace necesita un secreto que permita identificar la invitación y que no sea descifrable.
- **Decisión:** generar el token con `SecureRandom`, enviarlo al destinatario y guardar su hash SHA-256 en la base de datos.
- **Alternativas consideradas:**
    - **Usar el ID de la invitación:** facilitaría enumerar enlaces y probar invitaciones ajenas.
    - **Guardar el token original en la base de datos:** si se expusiera la base, también quedarían expuestos enlaces todavía válidos.
- **Motivo de la decisión:** la aleatoriedad dificulta adivinar tokens y persistir el hash reduce el impacto de una filtración de datos. El enlace enviado al usuario conserva el token original para que el backend pueda verificarlo.

### 5. Las invitaciones vencen y se aceptan una sola vez

- **Contexto:** un enlace de invitación no debería seguir habilitando el ingreso al grupo indefinidamente ni poder reutilizarse luego de aceptado.
- **Decisión:** asignar una expiración (siete días por defecto) y registrar `acceptedAt` cuando se acepta.
- **Alternativas consideradas:**
    - **No establecer vencimiento:** un enlace compartido o filtrado podría seguir siendo válido sin límite de tiempo.
    - **Permitir reutilizar la invitación:** habilitaría procesar varias veces un mismo enlace y dejaría ambiguo su estado después de la aceptación.
- **Motivo de la decisión:** la fecha de expiración limita la vigencia del enlace y `acceptedAt` permite reconocer que ya fue consumido. El valor predeterminado se configura mediante `app.invitation.expiration`.

### 6. La aceptación bloquea la invitación durante su procesamiento

- **Contexto:** dos solicitudes simultáneas podrían leer la misma invitación como pendiente e intentar incorporarla más de una vez.
- **Decisión:** buscar la invitación con un pessimistic locking de escritura durante el proceso de aceptación.
- **Alternativas consideradas:**
    - **Leer y actualizar sin bloqueo:** ambas solicitudes podrían validar el estado antes de que alguna registre la aceptación, creando una race condition.
- **Motivo de la decisión:** el bloqueo serializa las aceptaciones concurrentes de la misma invitación para que la validación y el cambio de estado no compitan.

### 7. La identidad proviene de la autenticación

- **Contexto:** crear grupos, invitar y aceptar son acciones atribuidas a usuarios concretos.
- **Decisión:** tomar el username del contexto de autenticación, en lugar de recibirlo como dato elegido por el cliente. Al aceptar, verificar además que sea el usuario destinatario de la invitación.
- **Alternativas consideradas:**
    - **Recibir el username del actor en el cuerpo de la solicitud:** permitiría que el cliente intentara actuar en nombre de otra persona.
    - **Aceptar el token sin verificar el destinatario:** cualquier usuario que obtuviera el enlace podría incorporarse al grupo.
- **Motivo de la decisión:** la identidad queda asociada a la sesión autenticada y la invitación solo puede ser aceptada por el usuario seleccionado.

### 8. La consulta del enlace es pública, pero la aceptación requiere autenticación

- **Contexto:** el invitado necesita abrir el enlace y conocer el grupo antes de decidir si acepta; la incorporación, en cambio, debe asociarse a una cuenta concreta.
- **Decisión:** permitir consultar `GET /groups/invitations/{token}` sin autenticación y exigir autenticación para `POST /groups/invitations/{token}/accept`.
- **Alternativas consideradas:**
    - **Exigir autenticación también para consultar los detalles:** impediría mostrar la información del grupo a una persona que todavía no haya iniciado sesión.
    - **Permitir aceptar sin autenticación:** no se podría verificar la identidad del destinatario ni asociar la membresía a una cuenta autenticada.
- **Motivo de la decisión:** la consulta facilita presentar el enlace y sus detalles; la aceptación mantiene el control de identidad y autorización.