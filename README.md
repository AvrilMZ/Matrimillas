# Matrimillas - Grupo 01
Aplicación para repartir las tareas del hogar de forma justa mediante una economía de puntos entre los integrantes de un grupo.

* **URL:** https://grupo-01.tp1.ingsoft1.fiuba.ar/ 
* **Elevator pitch**: [Youtube link](https://www.youtube.com/watch?v=MQ_MeSaRXjs) o tambien [en docs](docs/elevator_pitch.mp4).

> Ingeniería de Software I

## Subproyectos

### [Backend](./backend/README.md)

Proyecto Java/Spring Boot que implementa la lógica de dominio.

### [Frontend](./frontend/README.md)

Proyecto TypeScript/React que expone una interfaz para interactuar con la lógica de negocio.

### [Ingress](./ingress/README.md)

Proxy reverso, solo Docker. Redirige requests HTTP a los distintos contenedores según su configuración. Se usa para exponer varios contenedores bajo un mismo dominio HTTP.

## Requisitos previos

- **Docker y Docker Compose**: alcanza para levantar todo el sistema.
- Solo si se quieren correr los proyectos por separado, sin Docker:
  - **Backend:** JDK 21 y Maven 3.9 (o el wrapper `./mvnw` del backend, que solo requiere el JDK).
  - **Frontend:** Node 22 y npm.

## Levantar el proyecto

El sistema completo se levanta con Docker Compose desde la raíz del repositorio:

```bash
docker compose --profile dev up -d --build --remove-orphans
```

Para habilitar el superadmin, configure `SUPERADMIN_USERNAME`, `SUPERADMIN_EMAIL` y `SUPERADMIN_PASSWORD` en el entorno antes de iniciar el backend. Las tres variables son obligatorias en conjunto; si no se define ninguna, no se crea un superadmin. Use una contraseña única de al menos 12 caracteres y no la guarde en archivos versionados. Al iniciar, la aplicación crea esa cuenta si no existe; si el nombre ya pertenece a un usuario común, solo lo eleva cuando coinciden el email y la contraseña configurados. El registro público nunca puede asignar un rol administrativo.

Para ejecutar cada componente por separado (por ejemplo, el frontend en modo desarrollo), ver los README de [backend](./backend/README.md) y [frontend](./frontend/README.md).

## Tests

Desde la raíz del repositorio:

```bash
(cd backend && ./mvnw clean verify)        # formato (spotless) + tests + cobertura ≥ 80 %
(cd frontend && npm run lint && npm test)  # lint + tests del frontend
```

(Más detalle en el README de [backend](./backend/README.md#tests) y de [frontend](./frontend/README.md#tests).)

## Arquitectura

### Capas

![Diagrama de capas](docs/diagrams/layers.png)

Usamos una organización en 3 tiers (Frontend/Backend/DB), con el backend subdividido en 3 layers (Controladores/Servicios/Repositorios)

### Desarrollo

![Diagrama del layout de desarrollo](docs/diagrams/dev.png)

Este proyecto soporta levantar cada subproyecto en su modo de desarrollo, con sus dependencias mínimas. Revisen las instrucciones detalladas del [backend](./backend/README.md) y del [frontend](./frontend/README.md) según corresponda.

Por defecto, el frontend se encuentra en el puerto 5173 y el backend en el puerto 8080.

### Docker local

![Diagrama del entorno local, mostrando cómo se anidan los contenedores](docs/diagrams/local.png)

Al levantar el sistema con `docker compose`, cada componente se ejecuta en su propio contenedor.

#### Enlaces 

| Servicio | URL |
| --- | --- |
| App | http://localhost:20000 |
| Swagger | http://localhost:20000/api/swagger-ui/index.html |
| Mailpit (mails de invitación y reseteo de clave) | http://localhost:20002 |
| Adminer (base de datos) | http://localhost:20000/adminer |
| Logs | http://localhost:20000/logs |

> La base se recrea cada vez que se reinicia el backend (`ddl-auto=create-drop`); los usuarios tienen que volver a ser creados.

### Entorno de producción

![Diagrama del entorno de producción, mostrando cómo se anidan los contenedores](docs/diagrams/server.png)

El sistema se despliega en un servidor provisto por la cátedra, donde el grupo dispone de:

- Usuario `grupo-01`: Usuario Unix con una [instancia propia de Docker (modo rootless)](https://docs.docker.com/engine/security/rootless/) y un GitLab Runner dedicado. 
- Dominio `https://grupo-01.tp1.ingsoft1.fiuba.ar/`: Un proxy reverso administrado por la cátedra redirige las solicitudes al puerto base asignado al grupo, donde escucha el Ingress. 
- Puertos adicionales: Rango de puertos reservado para el grupo. Actualmente solo se utiliza uno para exponer la base de datos.

El despliegue es automático: el pipeline de GitLab CI/CD construye las imágenes y levanta el sistema cada vez que se integran cambios en la rama principal, según la etapa `deploy` de [`.gitlab-ci.yml`](.gitlab-ci.yml) y las variables de entorno definidas en [`.env.prod`](./.env.prod). 

## Documentación
La documentación de cada rol está dentro del directorio [documentos](docs/) dividida por cada sprint.
Para cada rol se encuentra la documentación en: `docs/sprint<x>/<rol>-docs`
