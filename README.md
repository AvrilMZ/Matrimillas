# Léeme primero

Este repositorio combina partes que se pueden usar tal cual, y ejemplos exageradamente artificiales.

Hay malas prácticas dejadas a propósito porque permiten demostrar algo fácilmente, pero que serían inaceptables en código de producción. Por ejemplo, los usuarios no deberian poder darse el rol de administrador sin más validación que marcar un checkbox.

A medida que naveguen el repo van a encontrar más ejemplos de este tipo. Si algo les llama la atención por parecer "mal hecho", probablemente sea intencional. En caso de dudas, consulten con algún ayudante en vez de asumir que es la forma correcta de hacerlo.

## Subproyectos

### [Backend](./backend/README.md)

Proyecto Java/Spring Boot que implementa la lógica de dominio.

### [Frontend](./frontend/README.md)

Proyecto TypeScript/React que expone una interfaz para interactuar con la lógica de negocio.

### [Ingress](./ingress/README.md)

Proxy reverso, solo Docker. Redirige requests HTTP a los distintos contenedores según su configuración. Se usa para exponer varios contenedores bajo un mismo dominio HTTP.

## Requisitos previos

- **Docker y Docker Compose** (ver más abajo): alcanza para levantar todo el sistema.
- Solo si quieren correr los proyectos por separado, sin Docker:
  - **Backend:** JDK 21 y Maven 3.9 (o el wrapper `./mvnw` del backend, que solo requiere el JDK).
  - **Frontend:** Node 22 y npm.

## Dominio de ejemplo incluidos en el template

El template trae dos entidades de dominio de ejemplo (`brands` y `products`) para mostrar cómo se estructura el backend, frontend y entidades de base de datos, pero **no tienen relación con el dominio del trabajo práctico, y están incompletos a propósito**. Si bien pueden dar una idea inicial, eventualmente necesitarán eliminar estas entidades e implementar las propias de su problema particular.

## Docker

Docker es una capa de abstracción que permite correr aplicaciones en un contexto parcialmente aislado llamado contenedor. Cada subproyecto tiene su propio `Dockerfile`, que define cómo se ejecuta su código.

Instalen Docker y Docker Compose siguiendo las instrucciones en https://docs.docker.com/get-docker/

Vamos a usar siempre `docker compose`, sin guion, que es la version moderna que instalan las instrucciones oficiales. Dependiendo de su sistema operativo, puede que cuenten tambien con `docker-compose` con guion, una version anterior que no funcionará correctamente sin cambios.

### Cómo correrlo

Para levantar todo el sistema con Docker Compose:

1. Revisen las variables de entorno en [`.env`](./.env). Los valores por defecto están pensados para desarrollo local, pero pueden necesitar cambios si hay conflicto de puertos u otra configuración específica de su máquina.

2. Levanten el sistema:

```bash
   docker compose up -d --build --remove-orphans
```

## CI/CD

Este proyecto está pensado para desplegarse a un servidor propio en la nube. Esto lo controla el archivo [`.gitlab-ci.yml`](.gitlab-ci.yml).

El pipeline tiene tres stages, que corren en orden:

1. **test:** `test-backend` (corre `mvn verify` y publica el reporte de tests y de coverage), `coverage-check` y `test-frontend` (lint y tests). Si un test falla, el pipeline se corta y no se despliega.
2. **build:** construye y sube las imágenes Docker de cada subproyecto que cambió (solo en `main`/`master`).
3. **deploy:** levanta el sistema en el servidor del grupo con `docker compose`.

**Coverage:** el backend debe tener al menos **80 %** de cobertura. El porcentaje se ve en el log del job `test-backend`. Si no se llega, el job `coverage-check` queda **naranja**: es una advertencia y no bloquea el deploy, pero hay que llegar al 80 % antes de la entrega.

### Cómo correr los tests

Desde la raíz del repo:

```bash
(cd backend && mvn verify)      # tests del backend + reporte en backend/target/site/jacoco/index.html
(cd frontend && npm test)       # tests del frontend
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

![Diagrama del layout de ejecución local, mostrando cómo se anidan los contenedores](docs/diagrams/local.png)

Este diagrama muestra cómo queda el sistema iniciado en docker. Se busca que sea lo más cercano posible al sistema que se desplegará en la nube, por lo que se agrega una serie de contenedores adicionales:

- Ingress: proxy invertido, reparte el tráfico entrante a los contenedores según la ruta.
- Adminer (`/adminer`): interfaz web para inspeccionar la base de datos directamente.
- Dozzle (`/logs`): visor de logs de todos los contenedores en tiempo real. Lee los logs directamente de Docker.

Son útiles para debuggear sin tener que entrar a cada contenedor a mano — por ejemplo, si algo falla en un request, revisar `/logs` suele dar la información necesaria para investigar el error.

### En la nube

![Diagrama del layout del servidor, mostrando cómo se anidan los contenedores](docs/diagrams/server.png)

Este diagrama muestra cómo queda desplegado el sistema una vez en la nube. Cada grupo tiene asignado:

- Un usuario unix `grupo-xx`, con una [instancia propia de docker](https://docs.docker.com/engine/security/rootless/) y gitlab-runner.
- Su propia URL (`https://grupo-xx.tp1.ingsoft1.fiuba.ar/`). Un reverse proxy gestionado por la cátedra enruta cada petición al puerto 2xx00, donde los contenedores del grupo correspondiente deben estar preparados para recibirlas.
- Los puertos 2xx01 a 2xx99, para disponer a voluntad. Por defecto solo se usa el puerto 2xx01 para exponer la base de datos.

El usuario de cada grupo corre el mismo stack que levantan localmente con `docker compose`. El despliegue a este servidor lo dispara GitLab CI/CD cada vez que corre el pipeline, siguiendo las instrucciones en la seccion `deploy` de [`.gitlab-ci.yml`](.gitlab-ci.yml) y las variables de entorno en [`.env.prod`](./.env.prod).

#### Enlaces utiles

- Adminer: https://grupo-xx.tp1.ingsoft1.fiuba.ar/adminer
- Dozzle: https://grupo-xx.tp1.ingsoft1.fiuba.ar/logs
- Swagger: https://grupo-xx.tp1.ingsoft1.fiuba.ar/api/swagger-ui/index.html
