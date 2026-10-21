# Reporte de ejecución — Sprint 2

**Grupo:** 01  
**Sprint:** SCRUM Sprint 2 (07/10/2026 – 21/10/2026)  
**Responsable de QA:** Avril Victoria Morfeo Zerbi  
**Fecha del reporte:** 21/10/2026  

---

## 1. Alcance

Durante este sprint se continuó con la suite de tests automatizados del backend y se mantuvo la verificación de cobertura en el pipeline de CI.

Las pruebas se mantuvieron divididas en tests unitarios de servicio y tests de capa web (`@WebMvcTest`), siguiendo el esquema del sprint anterior.

---

## 2. Bugs reportados

| Ticket | Descripción | Severidad | Estado |
| --- | --- |-----------| --- |
| SCRUM-115 | Opción "Admin" en SignUp: eliminar la opción, que no tiene sentido | Baja      | Finalizado |
| SCRUM-114 | Botón "Categories" en Group Config: redundante y sin funcionalidad | Baja      | Wontfix |
| SCRUM-113 | Mensajes de error al registrarse y añadir/editar una categoría: deben mostrarse solo tras enviar una solicitud con campos incorrectos | Baja      | Finalizado |
| SCRUM-112 | Deadline obligatorio al crear una actividad: eliminar la obligatoriedad | Baja      | Sin resolver |
| SCRUM-111 | Resetear contraseña debe blindar llamadas 200 OK: solo debe aceptarse el mail de recuperación | Media     | Finalizado |
| SCRUM-117 | UI Invitación al grupo: formulario de invitación, popup de confirmación, redirección y manejo de errores | Alta      | Finalizado |
| SCRUM-93 | Pantalla faltante de creación de grupo | Alta      | Finalizado |
| SCRUM-116 | Mensaje de error al eliminar una cuenta: no se muestra error al ingresar mal el username | Baja      | Sin resolver |
| SCRUM-118 | Usuario fantasma por token en localStorage: eliminar token de Remember Me al recibir 403 invalid token | Alta      | Sin resolver |
| SCRUM-119 | Categories en groups debe ser un dropdown | Baja | Sin resolver |
| SCRUM-120 | Repetir contraseña para resetearla: el sistema debe impedir que la nueva contraseña sea igual a la anterior | Baja | Sin resolver |

**SCRUM-114** se marcó como *wontfix*: el botón "Categories" está pensado como pestaña/sidebar y ganará funcionalidad cuando se añadan más opciones al `GroupConfig`; por ahora es la única pestaña.

Los tickets **SCRUM-112, SCRUM-116, SCRUM-118, SCRUM-119 y SCRUM-120** quedaron sin resolver al cierre del sprint.

---

## 3. Cobertura

| Momento | Cobertura |
| --- | --- |
| Al cierre del Sprint 1 (referencia) | 81,96 % |
| Al cierre del Sprint 2 | `[completar]` |

### Verificación en el pipeline

Se mantiene el job `coverage-check` con `allow_failure: false` para que falle si la cobertura cae por debajo del 80%, y la regla de "Pipelines must succeed" en la rama protegida.

---

## 4. Qué quedó sin cubrir

| Área | Motivo |
| --- | --- |
| SCRUM-95 | Sin tests automatizados en este sprint |
| SCRUM-29 | Sin tests automatizados en este sprint |
| SCRUM-112 | Bug sin resolver al cierre del sprint |
| SCRUM-116 | Bug sin resolver al cierre del sprint |
| SCRUM-118 | Bug sin resolver al cierre del sprint |
| SCRUM-119 | Bug sin resolver al cierre del sprint |
| SCRUM-120 | Bug sin resolver al cierre del sprint |
| SCRUM-114 | Marcado como *wontfix*: no se corregirá en el corto plazo |
| SCRUM-117 | Componente de frontend; los criterios de interfaz no se ejercen desde el backend |

---

## 5. Observaciones para el próximo sprint

1. **Resolver los bugs pendientes**: SCRUM-112, SCRUM-116, SCRUM-118, SCRUM-119 y SCRUM-120 quedaron abiertos y deben abordarse en el Sprint 3.
2. **Agregar tests para SCRUM-95 y SCRUM-29**: son las dos historias del sprint que quedaron sin cobertura automatizada.
3. **Mantener la cobertura**: la cobertura de cierre del Sprint 2 pasa a ser el nuevo piso; toda historia cerrada en el Sprint 3 debe venir acompañada de tests para no bloquear los merges.
