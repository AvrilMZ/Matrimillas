#### 1. Gestión de código de respuesta 400 ante reutilización de contraseña
A la hora de incorporar una nueva contraseña para poder resetearla correctamente solo se pedía un campo de respuesta único de contraseña, algo que no tiene mucho sentido porque se necesita adicionalmente la confirmación por seguridad y que ambas coincidan correctamente, además de poder validar que no se establezca una contraseña que ya ha sido establecida, en este caso la última, por lo que rebota con un 400 ante este caso y es mostrado en la UI al reaccionar al apretado del botón.

#### 2.  Modificación ResetPasswordDTO
Se incopora el campo para validación mutua junto con password y repeatPassword para que sea funcional en la UI y poder asignar de forma pronta la/s excepciones correspondientes para dicho caso con su código de error respectivo.

| Ubicación                                | Archivos                                            | Propósito                                                                                                                         |
| ---------------------------------------- | --------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| `config/`                                | `GlobalControllerExceptionHandler.java`             | Incorporar  PasswordReuseException para el caso de repetir misma contraseña ya establecida en el cambio.                          |
| `controllers/`                           | `UserRestController.java`                           | Incorporar respuesta de la API del método de resetPassword con TokenException + ReuseException.                                   |
| `model/user/exception/`                  | `PasswordReuseException.java`                       | Crear la clase de excepción para PasswordReuseException en los casos de reseteo de contraseña.                                    |
| `schemas/user/`                          | `ResetPasswordDTO.java`                             | Generar DTO para incorporar el campo de repetir contraseña con las validaciones que contiene password.                            |
| `services/`                              | `UserService.java, UserServiceImpl.java`            | Incorporar la excepción a la interfaz de UserService e implementarlo en UserServiceImpl para validaciones.                        |
| `backend/src/test/`                      | `UserRestControllerTest.java, UserServiceTest.java` | Incorporar Mockups para terminar de validar correctamente ante los cambios con la misma contraseña.                               |
| `frontend/src/api/schemas/`              | `ResetPasswordDTO.zod.ts`                           | DTO que recibe de la API para incorporar los campos de validación al front.                                                       |
| `frontend/src/components/ResetPassword/` | `ResetPassword.tsx`                                 | Componente para manejar el accionar de botón de resetPassword.                                                                    |
| `frontend/src/screens/`                  | `ResetPasswordScreen.tsx`                           | Pantalla para mostrar la respuesta de la api ante la validación de respuesta del repetir con la misma contraseña y lanzar el 400. |

### Decisiones de diseño

##### 1. Blindar y brindar información al usuario del error
*  **Contexto:** se necesita manejar una excepción ante el rebote del cambio con la misma contraseña de forma separada individualmente del blindaje para el login.
* **Decisión:** incorporar PasswordReuseException para la repitencia de contraseña en el reseteo con el lanzamiento del código de error 400, aparte del 401 en login. 
* **Alternativa/s:** Ninguna que sea rentable.
* **Motivo de la decisión:** separa correctamente junto al DTO una validación con un mensaje claro al usuario sobre lo que ocurrió para mantener un feedback correcto y no dejar a la libre interpretación al usuario que entiende que "hizo todo bien".
