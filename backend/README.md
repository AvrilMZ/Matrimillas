# Backend

Esto combina partes que se pueden usar tal cual, y ejemplos exageradamente artificiales.

## Requisitos

Para correr el backend sin Docker necesitan **JDK 21** y **Maven 3.9** (o usar el wrapper incluido: `./mvnw` en Linux/Mac, `mvnw.cmd` en Windows, que descarga Maven solo; en ese caso solo hace falta el JDK). Todos los comandos `mvn ...` de este README pueden reemplazarse por `./mvnw ...`.

## Cómo correrlo

### Compilar

```bash
mvn package -DskipTests
```

Esto genera un jar dentro de `target/`, usando el nombre del proyecto. Por defecto es `product-template-0.0.1-SNAPSHOT.jar`.

Por defecto, `mvn package` corre los tests antes de empaquetar el ejecutable. `-DskipTests` permite empaquetar más rápido, asumiendo que los tests ya se sabe que pasan.

### Ejecutar

1. Verificar variables de entorno y puertos en [application.properties](src/main/resources/application.properties). Por defecto la aplicación:
   - Expone la API en el puerto `8080` (`server.port`)
   - Expone el healthcheck del contenedor (`management.server.port`) en el puerto `8081`
   - Usa la base de datos configurada en el `docker compose`

2. Levantar la base de datos. La configuración por defecto usa la que expone el `docker compose` de la raíz del repositorio (no el de esta carpeta), así que no hace falta cambiar nada. Se levanta con:

   ```bash
   docker compose up -d db
   ```

3. Después de compilar:

   ```bash
   java -jar target/product-template-0.0.1-SNAPSHOT.jar
   ```

4. Con ambos corriendo, deberían poder acceder a los docs de Swagger en http://localhost:8080/swagger-ui/index.html y hacer requests.

### Swagger/OpenAPI

Este proyecto genera documentación de Swagger a partir de anotaciones en el código. También puede usarse para invocar los endpoints directamente.

Según el entorno:

- Desarrollo local (sin Docker): http://localhost:8080/swagger-ui/index.html
- Docker local: http://localhost:20000/api/swagger-ui/index.html
- Nube: https://grupo-xx.tp1.ingsoft1.fiuba.ar/api/swagger-ui/index.html

Van a tener que reemplazar el número de grupo según corresponda.

#### Cómo autenticarse en Swagger

Casi todos los endpoints requieren un JWT. Para probarlos desde Swagger:

1. Crear un usuario con `POST /users` (body: `username`, `password` y `role`, que puede ser `USER` o `ADMIN`), o loguearse con `POST /sessions` si ya existe.
2. Copiar el `accessToken` de la respuesta.
3. Apretar el botón **Authorize** (arriba a la derecha), pegar el token y confirmar.

Crear brands y products (`POST /brands`, `POST /products`) y borrar products (`DELETE /products/{id}`) solo lo puede hacer un usuario con rol `ADMIN`; sin ese rol devuelve 403. El resto de los endpoints de brands y products solo piden estar autenticado. El access token vence a los 30 minutos: pueden pedir uno nuevo con `POST /sessions`.

### Tests

```bash
mvn verify
```

El reporte de cobertura se genera en [target/site/jacoco/index.html](./target/site/jacoco/index.html) (abrirlo en el navegador).

**Cobertura mínima: 80 %.** Localmente `mvn verify` falla si la cobertura de instrucciones del backend es menor al 80 % (regla `check` del plugin `jacoco-maven-plugin` en el [pom.xml](./pom.xml)).

En el pipeline de GitLab el porcentaje se ve en el job `test-backend`, y el job `coverage-check` queda **naranja** (advertencia, no bloquea el deploy) si no se llega al 80 %. Ver la sección CI/CD del [README raíz](../README.md#cicd).

El template arranca con una cobertura de ~82 %, pero eso es solo porque los ejemplos ya vienen con sus tests. Todo el código nuevo que agreguen (y lo que dejaron para que implementen, como el manejo de JWT y refresh token, que no tiene tests propios) baja el porcentaje, así que tienen que sumar tests para mantenerse en el 80 %.

## Referencia

### Documentación de referencia

Para más referencia, revisen las siguientes secciones:

- [Documentación oficial de Apache Maven](https://maven.apache.org/guides/index.html)
- [Guía de referencia del plugin Maven de Spring Boot](https://docs.spring.io/spring-boot/4.0/maven-plugin)
- [Spring Web](https://docs.spring.io/spring-boot/4.0/reference/web/servlet.html)
- [Spring Security](https://docs.spring.io/spring-boot/4.0/reference/web/spring-security.html)
- [Spring Data JPA](https://docs.spring.io/spring-boot/4.0/reference/data/sql.html#data.sql.jpa-and-spring-data)

### Guías

Las siguientes guías muestran cómo usar algunas features concretamente:

- [Building a RESTful Web Service](https://spring.io/guides/gs/rest-service/)
- [Serving Web Content with Spring MVC](https://spring.io/guides/gs/serving-web-content/)
- [Building REST services with Spring](https://spring.io/guides/tutorials/rest/)
- [Securing a Web Application](https://spring.io/guides/gs/securing-web/)
- [Spring Boot and OAuth2](https://spring.io/guides/tutorials/spring-boot-oauth2/)
- [Authenticating a User with LDAP](https://spring.io/guides/gs/authenticating-ldap/)
- [Accessing Data with JPA](https://spring.io/guides/gs/accessing-data-jpa/)

### Overrides del Maven Parent

Por el diseño de Maven, los elementos se heredan del POM padre al POM del proyecto. Aunque la mayor parte de esa herencia está bien, también hereda elementos no deseados como `<license>` y `<developers>`. Para evitarlo, el POM del proyecto contiene overrides vacíos de esos elementos. Si cambian manualmente a un padre distinto y sí quieren esa herencia, hay que sacar esos overrides.
