# Frontend

Esto combina partes que se pueden usar tal cual, y ejemplos exageradamente artificiales.

## Principales herramientas usadas

- [React](https://react.dev/)
- [React-query](https://tanstack.com/query/latest/docs/framework/react/overview),
  para sincronizar estado entre frontend y backend
- [Wouter](https://github.com/molefrog/wouter), una librería mínima de navegación SPA
- [ESLint](https://eslint.org/docs/latest/use/core-concepts/)
- [Vitest](https://vitest.dev/guide/)
- [Testing library](https://testing-library.com/docs/), específicamente para
  [React](https://testing-library.com/docs/react-testing-library/intro/)

## Estructura del proyecto

- `components/`: piezas de UI reutilizables entre pantallas.
- `screens/`: pantallas completas, una por vista de la aplicación.
- `services/`: llamadas a la API del backend.
- `models/`: lógica de dominio (usualmente tipos y validaciones, dependiendo del backend para las partes donde no deberiamos confiar en un dispositivo controlado por el usuario)

## Cómo correrlo

Hay dos formas de correr el frontend:

### Opción A: servidor de desarrollo standalone

1. Instalar dependencias:

```bash
   npm install
```

2. Verificar las variables de entorno propias de este modo. Pueden modificarse en el archivo de entorno compartido (`frontend/.env`) o en su sobrecarga local que no se committea y por tanto no se comparte con el equipo (`frontend/.env.local`).

   **Importante:** este `.env` es completamente independiente del `.env` de la raíz del repo. Uno es para el servidor de desarrollo, el otro para uso de `docker compose`.

3. Correr:

```bash
   npm run dev
```

4. Acceder en http://localhost:5173/
5. La UI puede levantar sin depender de otros proyectos, pero necesita al backend corriendo para hacer algo más que mostrar errores. Por defecto el servidor de desarrollo del frontend usa [el servidor de desarrollo del backend](backend/README.md#ejecutar)

### Opción B: como parte de todo el sistema (`docker compose up` desde la raíz)

La imagen docker que genera este subproyecto está preparada para recibir variables de entorno inyectadas en tiempo de arranque del contenedor, permitiendo su uso en multiples entornos. Por esto, **no usa `frontend/.env`**.

Al arrancar el contenedor se sobreescribe un archivo `env-config.js` que define un objeto global `window._env_` con las variables de entorno. La app lee este objeto en tiempo de ejecución. De esta manera se puede lograr comportamiento dependiente del entorno sin tener que modificar los archivos ya compilados.

### Tests

```bash
npm test
```
