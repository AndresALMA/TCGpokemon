<p align="center"> <img src="./BE/docs/assets/images/pokemon-tcg.png" alt="Pokemon TCG"/> </p>

# Pokémon Trading Card Game

El Pokémon Trading Card Game, inspirado en el universo creado por Nintendo, es un juego de cartas estratégico en el que los
jugadores asumen el rol de entrenadores Pokémon que compiten entre sí utilizando mazos personalizados. Cada jugador construye su
estrategia combinando Pokémon, cartas de energía y cartas de entrenador, buscando derrotar a los Pokémon rivales mediante
ataques, habilidades y decisiones tácticas a lo largo de la partida.

A diferencia de otros juegos de estrategia tradicionales, el Pokémon TCG combina planificación y adaptabilidad, ya que el
éxito depende tanto de la construcción del mazo como de la toma de decisiones en tiempo real. Los jugadores deben
gestionar recursos, evolucionar sus Pokémon y anticipar los movimientos del oponente para obtener ventaja en el combate.

En este contexto, como parte de la materia Programación III, se presenta el desafío de desarrollar una versión digital
del juego de cartas Pokémon, implementando tanto el front-end como el back-end de la aplicación. Este proyecto permitirá
poner en práctica conceptos fundamentales de desarrollo de software, incluyendo la arquitectura cliente-servidor, el
diseño de APIs, la gestión del estado del juego y la interacción entre múltiples jugadores.

Los estudiantes deberán modelar las entidades del juego, definir las reglas principales y garantizar una experiencia de
usuario fluida e interactiva, integrando lógica de negocio con una interfaz clara y funcional.

Este desafío propone una experiencia completa que combina estrategia, diseño y programación, permitiendo aplicar los
conocimientos adquiridos en un entorno práctico y motivador.


<p align="center"> <img src="./BE/docs/assets/images/UTN-FRC_logo.png" alt="UTN - FRC"/> </p>

<p align="center"> <img src="./BE/docs/assets/images/Tup_completo_negro_transparente.png" alt="TUP"/> </p>

---

## Stack técnico

| Capa | Tecnología |
|------|-----------|
| Backend | Java 21 · Spring Boot 3 · Spring WebSocket (STOMP/SockJS) |
| Base de datos | PostgreSQL 15 · Flyway (54 migraciones) |
| Frontend | Angular 21 · Tailwind CSS · Signals |
| Tests BE | JUnit 5 · Mockito · JaCoCo (≥ 80 %) |
| Tests FE | Playwright (E2E) |
| Contenedores | Docker Compose |

## Arquitectura

```mermaid
graph TD
    FE["Angular 21\n:4200"] -->|REST| BE["Spring Boot\n:8080"]
    FE -->|WebSocket STOMP| BE
    BE -->|JPA| DB[(PostgreSQL\n:5432)]
    BE --> Engine["GameEngine\n(sin Spring)"]
    Engine --> State["GameState\n(snapshot JSON)"]
    State --> DB
```

## Ejecución local

### 1. Base de datos

```bash
docker compose up -d
```

### 2. Backend

```bash
cd BE
mvn spring-boot:run
```

Flyway aplica las 54 migraciones automáticamente.  
Swagger UI: `http://localhost:8080/swagger-ui.html`

### 3. Frontend

```bash
cd FE
npm install
npm run start
```

App en `http://localhost:4200`.

## Tests

```bash
# Backend
cd BE && mvn test

# E2E (Playwright)
cd FE && npm run e2e
```

> **E2E en CI / Servidores Offline:** Los tests de Playwright están configurados para detectar automáticamente si el backend (`localhost:8080`) y el frontend (`localhost:4200`) están activos. Si los servidores están apagados, los tests se omitirán automáticamente de forma limpia (exit code `0`) en lugar de provocar fallos en el pipeline.

> **Importante (Java):** el backend y JaCoCo están configurados para **Java 21**. Si corrés `mvn test/verify` con Java 25, JaCoCo puede fallar por incompatibilidad de versión de bytecode. Usá JDK 21 para evitarlo.

## Decisiones de diseño

Ver [`docs/decisions/`](docs/decisions/) para los ADRs.

## Seed de datos

- 461+ cartas certificadas de los sets **xy1** (XY Base), **bw10** (Plasma Blast) y **sv3pt5** (151)
- Deck seed: **"Charizard EX Fire"** — jugador 1 (migración V19)
- Jugadores seed: `player1` / `player2`
