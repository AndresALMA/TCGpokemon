# Manual de despliegue

## Requisitos

- Docker 24+ y Docker Compose v2
- Java 21 (para build local)
- **Nota:** JaCoCo está configurado para Java 21. Si ejecutás `mvn test/verify` con Java 25, puede fallar por incompatibilidad de bytecode.
- Node 20+ (para build FE)

## Despliegue con Docker Compose

```bash
# 1. Clonar el repo
git clone <repo-url>
cd tpi-pokemon-2w1-04

# 2. Variables de entorno (opcional — los defaults funcionan localmente)
cp .env.example .env   # si existe

# 3. Levantar todo
docker compose up --build -d

# 4. Verificar
docker compose ps
curl http://localhost:8080/actuator/health
```

La app queda disponible en `http://localhost:4200`.  
Swagger en `http://localhost:8080/swagger-ui.html`.

## Flyway — migraciones

Las migraciones se aplican automáticamente al iniciar el backend.  
Para ver el estado:

```bash
cd BE
mvn flyway:info
```

Para reparar un checksum roto (solo desarrollo):

```bash
mvn flyway:repair
```

## Build manual (sin Docker)

### Backend

```bash
cd BE
mvn clean package -DskipTests
java -jar target/tpi-pokemon-*.jar
```

### Frontend

```bash
cd FE
npm ci
npm run build
# Archivos en FE/dist/ — servir con cualquier servidor estático
```

## Variables de entorno del backend

| Variable | Default | Descripción |
|----------|---------|-------------|
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/pokemon_tcg` | URL de la BD |
| `SPRING_DATASOURCE_USERNAME` | `postgres` | Usuario BD |
| `SPRING_DATASOURCE_PASSWORD` | `postgres` | Contraseña BD |
| `ALLOWED_ORIGINS` | `http://localhost:4200` | CORS — separar con coma para múltiples |
