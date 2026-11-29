# FE — Pokémon TCG (Angular)

Frontend del TP Integrador de Programación III (UTN FRC).

## Angular 21

Este proyecto usa **Angular 21+** según lo requerido por la cátedra (ver `docs/reqs/README_summary.md` y `utils/TUP_3C_PIII_TPI_POKEMON_TCG.pdf`).

Características del stack:
- **Angular 21** — standalone components, signals, `@for`/`@if` control flow
- **Build**: `@angular/build` (Vite/esbuild)
- **Sin NgModules** — todo standalone

## Requisitos previos

- Node.js 20+ (recomendado 22+)
- npm 11+

## Cómo visualizar el frontend

```bash
cd FE
npm install
ng serve
```

El servidor de desarrollo arranca en `http://localhost:4200/`. Abrí esa URL en el navegador para ver la app.

También podés usar la opción de previsualización integrada del editor (**In Built Preview**) apuntando a `http://localhost:4200/` una vez que el servidor esté corriendo.

## Scripts disponibles

| Comando | Descripción |
|---------|-------------|
| `npm start` / `ng serve` | Inicia servidor de desarrollo en `:4200` |
| `ng build` | Compila para producción en `dist/` |
| `ng test` | Ejecuta tests unitarios |

## Estructura

```
src/app/
  core/           — servicios e infraestructura global
  shared/         — componentes y utilidades reutilizables
  features/       — dominios de negocio (pokedex, etc.)
```

Para más detalles sobre la estructura feature-driven, consultar la documentación del proyecto.
