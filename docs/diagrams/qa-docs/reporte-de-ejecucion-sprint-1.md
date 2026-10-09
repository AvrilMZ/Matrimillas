# Reporte de ejecución — Sprint 1

**Grupo:** 01 -
**Sprint:** SCRUM Sprint 1 (24/09/2026 – 07/10/2026) -
**Responsable de QA:** Sofía Alvarado Mudir -
**Fecha del reporte:** 07/10/2026

---

## 1. Alcance

Durante este sprint se construyó la suite de tests automatizados del backend desde cero
y se configuró la verificación de cobertura en el pipeline de CI.

Se cubrió:

- **Usuario** — registro, login, actualización de perfil y eliminación de cuenta
- **Grupos** — creación, consulta de miembros e invitación
- **Actividades** — creación, catálogo y eliminación

Las pruebas se dividieron en dos partes: tests unitarios de servicio, que verifican la
lógica de negocio con los repositorios mockeados, y tests de capa web (`@WebMvcTest`),
que verifican el contrato HTTP — ruteo, códigos de estado, validación de entrada,
mapeo de errores y autenticación.

---

## 2. Casos ejecutados

| Suite                        | Casos  | Pasan  | Deshabilitados |
| ---------------------------- | ------ | ------ | -------------- |
| `UserServiceTest`            | 14     | 14     | 0              |
| `UserRestControllerTest`     | 12     | 9      | 3              |
| `GroupServiceTest`           | 13     | 13     | 0              |
| `GroupRestControllerTest`    | 15     | 15     | 0              |
| `GroupInvitationServiceTest` | 4      | 4      | 0              |
| `ActivityServiceTest`        | 17     | 17     | 0              |
| `ActivityRestControllerTest` | 12     | 12     | 0              |
| **Total**                    | **87** | **84** | **3**          |

Los 3 casos deshabilitados corresponden a defectos reportados en Jira. Están marcados
con `@Disabled` referenciando el ticket correspondiente, de modo que la falla queda
documentada en el código sin bloquear el pipeline. Deben rehabilitarse cuando los
bugs se corrijan.

El detalle de cada caso, con su trazabilidad al criterio de aceptación, está en
`casos-de-prueba.md`.

---

## 3. Bugs reportados

| Ticket   | Descripción                                                                     | Severidad | Estado     |
| -------- | ------------------------------------------------------------------------------- | --------- | ---------- |
| SCRUM-87 | `GET /activities/catalog` devuelve 401 para cualquier usuario autenticado       | Alta      | Finalizado |
| SCRUM-88 | Acceso denegado devuelve 401 y no 403                                           | Baja      | Finalizado |
| SCRUM-89 | Eliminar una actividad completada devuelve 403 en vez de 409                    | Baja      | Finalizado |
| SCRUM-90 | `PATCH /user` devuelve 500 por validaciones declaradas sobre `Optional<String>` | Alta      | En curso   |
| SCRUM-91 | `PATCH /user` sin autenticación devuelve 403 y no 401                           | Baja      | En curso   |

Los cinco se detectaron a partir de tests que fallaban y se verificaron manualmente
contra la API antes de reportarse. Cada ticket incluye pasos para reproducir,
resultado esperado contra obtenido, evidencia y severidad.

**SCRUM-90** dejó inutilizable la actualización de perfil.

---

## 4. Cobertura

| Momento                            | Cobertura |
| ---------------------------------- | --------- |
| Línea de base, al comenzar a medir | 57,22 %   |
| Al cierre del sprint               | 81,96 %   |

Siendo este el primer sprint, no hay un valor previo con el cual comparar: el 57,22%
corresponde al estado del proyecto cuando se incorporó la medición, en buena parte
código de ejemplo provisto por la cátedra. **El valor de referencia que debe
mantenerse o superarse en el Sprint 2 es el 81,96% de cierre.**

La métrica es el contador `INSTRUCTION` de JaCoCo a nivel `BUNDLE`, que es el mismo
que evalúa la regla del `pom.xml`.

### Verificación en el pipeline

Se configuró el job `coverage-check` para que falle si la cobertura cae por debajo
del 80% (`allow_failure: false`), y se habilitó "Pipelines must succeed" en la rama
protegida. En consecuencia, un merge request que baje la cobertura del mínimo no
puede mergearse.

---

## 5. Qué quedó sin cubrir

| Área                                | Motivo                                                                                                                                          |
| ----------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------- |
| SCRUM-54 — Reseteo de clave         | La historia quedó en curso al cierre del sprint; no hay implementación estable contra la cual escribir tests                                    |
| Criterios de interfaz de SCRUM-50   | La opción "invitar miembro" y el popup de aceptación son de frontend y no se ejercen desde el backend                                           |
| Casos borde de invitación           | Token desconocido, invitación vencida e invitación ya aceptada quedaron fuera del recorte; los criterios de aceptación sí están todos cubiertos |
| `RefreshTokenService`, `JwtService` | Infraestructura de autenticación provista por la plantilla de la cátedra                                                                        |

---

## 6. Observaciones para el próximo sprint

1. **Rehabilitar los tests deshabilitados** a medida que SCRUM-90 y SCRUM-91 se corrijan. Son 6 casos que hoy no se ejecutan.
2. **El 81,96% es ahora el piso.** Toda historia que se cierre en el Sprint 2 necesita tests que la acompañen, o la cobertura para no bloquear los merges.
3. **Escribir los tests sobre la rama del desarrollador**, antes de que la historia se mergee, acorta el ciclo de detección: tres de los cinco bugs de este sprint se encontraron después del merge a `dev`.
4. **No existe endpoint para modificar una actividad** (`PATCH` o `PUT`), lo que impide verificar manualmente varios escenarios de SCRUM-56. Conviene evaluar si falta en el alcance.
