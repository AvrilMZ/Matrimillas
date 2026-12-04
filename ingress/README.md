# Ingress

Este es un proxy reverso simple.

## Principales herramientas usadas

- [nginx](https://docs.nginx.com/nginx/admin-guide/web-server/reverse-proxy/)

## Cómo correrlo

Este servicio **solo debe correrse como parte del `docker compose` del repo raíz** — las redirecciones configuradas, por ejemplo `proxy_pass http://backend:8080`, solo tienen sentido porque allí se define donde hallar a "`backend`".

## Qué hace

Reparte las requests HTTP entrantes hacia los distintos contenedores según la URL solicitada, siguiendo las reglas definidas en [`nginx.conf`](./nginx.conf). Al día de hoy, las rutas configuradas son:

| Ruta                | Va hacia          | Para qué sirve                                     |
| ------------------- | ----------------- | -------------------------------------------------- |
| `/api`              | Backend           | La API del sistema                                 |
| `/adminer`          | Adminer           | Interfaz web para inspeccionar la base de datos    |
| `/logs`             | Dozzle            | Visor de logs de todos los contenedores            |
| `/ingress-health`   | El propio ingress | Healthcheck del contenedor (no es parte de la app) |
| cualquier otra ruta | Frontend          | La aplicación web                                  |

Si agregan un nuevo servicio al `docker-compose.yml` y quieren exponerlo bajo el mismo dominio, es acá ([`nginx.conf`](./nginx.conf)) donde tienen que agregar la regla de ruteo correspondiente.

Para ver cómo encaja este proxy en el resto del sistema (y cómo se ve lo mismo una vez desplegado en la nube), ver el diagrama de arquitectura en el [README raíz](../README.md#Arquitectura).
