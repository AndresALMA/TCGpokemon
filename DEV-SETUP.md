# Dev Setup — Pokémon TCG

Guía para levantar el proyecto completo (Backend + Frontend) en Windows.

---

## Requisitos previos

| Herramienta | Versión recomendada | Descarga |
|-------------|---------------------|----------|
| Java JDK | 21 | https://www.oracle.com/java/technologies/downloads/#java21 |
| Node.js | 18+ | https://nodejs.org |
| Docker Desktop | Cualquier versión reciente | https://www.docker.com/products/docker-desktop |

> **Importante:** el proyecto requiere Java 21. Si tenés múltiples versiones instaladas, asegurate de apuntar `JAVA_HOME` a la 21 antes de levantar el backend.

---

## 1. Clonar el repositorio

```cmd
git clone https://github.com/2026-P3-BE/tpi-pokemon-2w1-04.git
cd tpi-pokemon-2w1-04
```

---

## 2. Base de datos (PostgreSQL con Docker)

Desde la raíz del proyecto (donde está `docker-compose.yml`):

```cmd
docker-compose up -d
```

Esto levanta un contenedor de PostgreSQL en el puerto `5432` con:
- **DB:** `pokemon_tcg`
- **Usuario:** `postgres`
- **Contraseña:** `postgres`

Para verificar que está corriendo:

```cmd
docker ps
```

Deberías ver `tpi-pokemon-2w1-04-postgres-1` con estado `Up`.

---

## 3. Backend (Spring Boot)

### Configurar JAVA_HOME

Abrí una terminal CMD y seteá la variable antes de correr Maven:

```cmd
set JAVA_HOME=C:\Program Files\Java\jdk-21
```

> Ajustá el path si tu JDK 21 está instalado en otro directorio.  
> Para verificar: `"%JAVA_HOME%\bin\java" -version` debe mostrar `java version "21"`.

### Levantar el backend

```cmd
cd BE
mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Duser.timezone=UTC"
```

El servidor levanta en `http://localhost:8080`.

**Warnings esperados (no son errores):**
- `DB: relation already exists, skipping` — Flyway detecta migraciones ya aplicadas, es normal.
- `Catalog synchronization failed` — falla de conexión a la API externa de Pokémon TCG, el sistema usa el caché local como fallback.
El servidor está listo cuando aparece:
```
Started Application in X.XXX seconds
```

---

## 4. Frontend (Angular)

En otra terminal, desde la raíz del proyecto:

```cmd
cd FE
npm install
npm start
```

El frontend levanta en `http://localhost:4200`.

> `npm install` solo es necesario la primera vez o después de hacer `git pull` con cambios en `package.json`.

---

## 5. Flujo de la aplicación

```
localhost:4200          → Seleccionar o crear jugador
localhost:4200/lobby    → Ver partidas disponibles, crear partida, generar mazo
localhost:4200/game/:id → Tablero de juego
localhost:4200/pokedex  → Explorador de cartas (datos externos)
```

---

## 6. Resumen de comandos

```cmd
# Terminal 1 — Base de datos (raíz del proyecto)
docker-compose up -d

# Terminal 2 — Backend
cd BE
set JAVA_HOME=C:\Program Files\Java\jdk-21
mvnw.cmd spring-boot:run -Dspring-boot.run.jvmArguments="-Duser.timezone=UTC"

# Terminal 3 — Frontend
cd FE
npm install
npm start
```

---

## 7. Puertos

| Servicio | Puerto |
|----------|--------|
| Frontend (Angular) | 4200 |
| Backend (Spring Boot) | 8080 |
| PostgreSQL | 5432 |

---

## 8. Problemas frecuentes

### `"." no se reconoce como comando`
Usá `mvnw.cmd` en lugar de `./mvnw` en Windows CMD.

### `JAVA_HOME not found`
Seteá la variable antes de correr Maven: `set JAVA_HOME=C:\Program Files\Java\jdk-21`

### `invalid value for parameter "TimeZone": "America/Buenos_Aires"`
Agregá `-Dspring-boot.run.jvmArguments="-Duser.timezone=UTC"` al comando de Maven.

### Puerto 5432 ocupado
Otro proceso está usando PostgreSQL. Verificá con `netstat -ano | findstr 5432` y cerrá el servicio conflictivo, o cambiá el puerto en `docker-compose.yml`.
