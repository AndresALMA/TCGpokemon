# 🚀 Pokémon TPI - Backend Instructions (CLI-First Guide)

¡Bienvenido a la consola! Dominar la terminal no es solo un atajo; es la base de cualquier desarrollador profesional. Este documento te guiará para configurar, compilar, testear y ejecutar el backend de la aplicación Pokémon TCG **enteramente desde la línea de comandos**, sin depender de la "magia" o las configuraciones ocultas de ningún IDE.

---

## 🛠 1. Requisitos Previos

Antes de ejecutar cualquier comando, asegurate de tener instalado en tu sistema:
*   **Java 21** (JDK).
*   **PostgreSQL** corriendo localmente.

---

## 💻 2. Configuración de Variables de Entorno

Para que Maven y Spring Boot sepan dónde está Java 21 y cómo conectarse a la base de datos, tenés que setear estas variables en tu terminal activa. 

> [!IMPORTANT]
> Estas variables solo persisten en la pestaña de la terminal que tenés abierta. Si cerrás la terminal o abrís otra, tenés que volver a ejecutarlas.

### En Windows (PowerShell) — *Recomendado*
```powershell
# 1. Decile a Maven dónde está tu JDK 21
$env:JAVA_HOME="C:\Program Files\Java\jdk-21"

# 2. Configura los accesos a la base de datos
$env:DB_URL="jdbc:postgresql://localhost:5432/pokemon_tcg?options=-c%20TimeZone=UTC"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="<tu-password-local>"

# 3. Forzar zona horaria UTC en la JVM (Evita errores de incompatibilidad de TimeZone)
$env:JAVA_TOOL_OPTIONS="-Duser.timezone=UTC"

# 4. (Opcional) Desactivar llamadas externas si no tenés API Key
$env:POKEMON_TCG_SYNC_ENABLED="false"
```

### En Windows (CMD - Command Prompt)
```cmd
set JAVA_HOME=C:\Program Files\Java\jdk-21
set DB_URL=jdbc:postgresql://localhost:5432/pokemon_tcg?options=-c%%20TimeZone=UTC
set DB_USERNAME=postgres
set DB_PASSWORD=<tu-password-local>
set JAVA_TOOL_OPTIONS=-Duser.timezone=UTC
set POKEMON_TCG_SYNC_ENABLED=false
```

### En Linux / macOS (Bash / Zsh)
```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk  # Ajustá a tu ruta de JDK 21
export DB_URL="jdbc:postgresql://localhost:5432/pokemon_tcg?options=-c%20TimeZone=UTC"
export DB_USERNAME="postgres"
export DB_PASSWORD="<tu-password-local>"
export JAVA_TOOL_OPTIONS="-Duser.timezone=UTC"
export POKEMON_TCG_SYNC_ENABLED="false"
```

---

## ⚡ 3. Comandos Esenciales de Maven

En la carpeta raíz del backend (`/BE`), tenés a tu disposición el Maven Wrapper (`./mvnw.cmd` para Windows o `./mvnw` para Linux/Mac). Este script se encarga de descargar y usar la versión exacta de Maven que requiere el proyecto.

### A. Limpiar el proyecto
Borra la carpeta `/target` con todas las compilaciones y artefactos viejos. Ideal para arrancar de cero si algo raro pasa.
```bash
# Windows (PowerShell)
./mvnw.cmd clean

# Linux / Mac
./mvnw clean
```

### B. Compilar el código principal
Verifica que toda tu lógica de negocio compile perfectamente.
```bash
# Windows (PowerShell)
./mvnw.cmd compile

# Linux / Mac
./mvnw compile
```

### C. Compilar los Tests
Verifica que las clases de prueba compilen sin problemas de dependencias o tipado.
```bash
# Windows (PowerShell)
./mvnw.cmd test-compile

# Linux / Mac
./mvnw test-compile
```

### D. Ejecutar los Tests Unitarios e Integración
La verdadera prueba de fuego. Corre toda la suite de tests del sistema.
```bash
# Windows (PowerShell)
./mvnw.cmd test

# Linux / Mac
./mvnw test
```

### E. Empaquetar la aplicación (Generar el .jar)
Limpia, compila, corre tests y genera un archivo ejecutable `.jar` listo para producción dentro de `target/`.
```bash
# Windows (PowerShell)
./mvnw.cmd clean package

# Linux / Mac
./mvnw clean package
```

---

## 🏃 4. Cómo levantar el Servidor

Una vez configuradas las variables de entorno, podés levantar el servidor directamente con la tarea de Spring Boot:

```bash
# Windows (PowerShell)
./mvnw.cmd spring-boot:run

# Linux / Mac
./mvnw spring-boot:run
```

Una vez que veas en consola el mensaje de Spring indicando que se levantó en el puerto `8080`, podés interactuar con la app y ver la documentación interactiva (Swagger) en:
👉 [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html)

---

## ⚠️ 5. Solución a Problemas Comunes en la Terminal

### 1. Error: `"JAVA_HOME not found in your environment"`
*   **Por qué pasa:** Maven no sabe dónde encontrar el JDK.
*   **Solución:** Asegurate de correr `$env:JAVA_HOME="C:\Program Files\Java\jdk-21"` antes de cualquier comando en esa pestaña de la consola. Verificá que la carpeta exista realmente en tu disco.

### 2. Error de conexión a la Base de Datos (`Connection refused`)
*   **Por qué pasa:** Tu PostgreSQL no está levantado, el puerto está bloqueado, o el usuario/contraseña es incorrecto.
*   **Solución:** Asegurate de que PostgreSQL esté corriendo en tu máquina y que las variables `DB_USERNAME` y `DB_PASSWORD` coincidan con tus credenciales locales de Postgres.

### 3. "Mockito is currently self-attaching..."
*   **Por qué pasa:** Es un warning informativo de Java 21+ sobre agentes dinámicos.
*   **Solución:** No interrumpe la ejecución ni las pruebas de Maven. Podés ignorarlo con tranquilidad en la terminal.

### 4. Error: `FATAL: invalid value for parameter "TimeZone": "America/Buenos_Aires"`
*   **Por qué pasa:** Java detecta tu zona horaria local de Windows (ej: `America/Buenos_Aires`) y el driver de Postgres intenta setearla en la base de datos, pero el contenedor de Postgres no la reconoce como válida.
*   **Solución:** Forzá a la JVM a correr en UTC definiendo la variable de entorno `JAVA_TOOL_OPTIONS`:
    ```powershell
    $env:JAVA_TOOL_OPTIONS="-Duser.timezone=UTC"
    ```

### 5. Error: `Validate failed: Migrations have failed validation. Migration checksum mismatch for migration version X`
*   **Por qué pasa:** Modificaste una migración SQL (ej: `V2__...sql`) localmente después de que Flyway ya la hubiera ejecutado y guardado su firma ("checksum") en la base de datos.
*   **Solución:** Como estás en desarrollo local en Docker, lo más sano y rápido es borrar el volumen persistido y recrear la base de datos limpia para que Flyway ejecute todo de cero:
    1. Parate en la raíz del proyecto (donde está `docker-compose.yml`) y ejecutá:
       ```powershell
       docker compose down -v
       ```
    2. Volvé a levantar el contenedor:
       ```powershell
       docker compose up -d
       ```
    3. Volvé a `/BE` y ejecutá `./mvnw.cmd spring-boot:run`.
