# Errores conocidos y cómo se resolvieron

Runbook vivo de errores que ya aparecieron en este proyecto. Antes de pelear con un
error, **buscá acá primero** (Ctrl+F por el mensaje). El agente `error-logger`
mantiene este archivo: consulta esta tabla y, si el error es nuevo, agrega una entrada.

## Cómo está organizado

Cada error es una sección con:

- **Síntoma** — el mensaje/stack tal como aparece (para poder buscarlo).
- **Dónde** — job de CI, comando, o archivo donde salta.
- **Causa raíz** — por qué pasa.
- **Solución** — pasos/comandos exactos que lo arreglan.
- **Prevención** — cómo evitar que vuelva (si aplica).
- **Visto** — fechas en que se repitió.

---

## 1. Card certification baseline is stale

- **Síntoma:**
  ```
  Error: Card certification baseline is stale. Run the auditor without --check.
      at main (scripts/audit-card-certification-baseline.mjs:276)
  Process completed with exit code 1.
  ```
- **Dónde:** job de CI `node scripts/audit-card-certification-baseline.mjs --check`.
- **Causa raíz:** el baseline `docs/card-certification/2026-06-07-implementation-baseline.json`
  se generó a partir del código (registry de efectos + tests que referencian cada carta).
  Cuando se agregan o renombran tests que tocan cartas (p. ej. `EffectRegistryFactoryTest`,
  `CardServiceTest`, `BattlePassServiceImplTest`), el archivo committeado queda desfasado
  respecto a lo que el auditor recalcula, y `--check` falla por diferencia exacta de bytes.
- **Solución:**
  ```bash
  node scripts/audit-card-certification-baseline.mjs   # SIN --check, regenera el JSON
  git add docs/card-certification/2026-06-07-implementation-baseline.json
  git commit -m "chore(be): regenerate card certification baseline"
  ```
  Después `node scripts/audit-card-certification-baseline.mjs --check` debe imprimir
  `Card certification baseline is current` y salir 0.
- **Prevención:** cada vez que se agregan/renombran tests de BE que referencian cartas,
  regenerar el baseline en el mismo commit. **Disparador frecuente: merges de `develop`**
  hacia la branch — tras cada `git pull`/merge, correr el auditor sin `--check` y verificar
  ANTES de pushear. Si CI falla pero local pasa, casi seguro tu branch está atrasada:
  `git pull` primero y volvé a regenerar.
- **Visto:** 2026-06-15 (recurrente — pasó varias veces; reapareció tras merge de develop).

---

## 2. WaitingRoomPage spec — route params vacíos / waitSeconds en 0

- **Síntoma:**
  ```
  Expected '' to be 'game-123'.
  Expected spy navigate to have been called with [ '/game', 'game-123' ] but was [ '/game', '' ].
  Expected 0 to be 1.   // waitSeconds
  ```
- **Dónde:** `FE/.../waiting-room-page.spec.ts` en `ng test`.
- **Causa raíz:** dos bugs del spec (el componente estaba bien):
  1. `provideRouter([])` estaba DESPUÉS del mock de `ActivatedRoute`. En la DI de Angular,
     cuando dos providers comparten token, gana el último del array → el `ActivatedRoute`
     de `provideRouter` pisaba al mock y los params llegaban vacíos.
  2. El `setInterval` de `waitSeconds` se creaba en `beforeEach` (zona real), no dentro de
     `fakeAsync`, así que `tick()` no lo avanzaba.
- **Solución:**
  1. Mover el `{ provide: ActivatedRoute, useValue: mock }` DESPUÉS de `provideRouter([])`.
  2. En el test de `waitSeconds`, re-inicializar el componente dentro del `fakeAsync`
     (`ngOnDestroy()` + `ngOnInit()`) para que `tick()` controle el timer.
- **Prevención:** en cualquier spec que mockee `ActivatedRoute` junto a `provideRouter`,
  el override del token va SIEMPRE después de `provideRouter`.
- **Visto:** 2026-06-15.

## 3. MatchmakingStaleRoomIntegrationTest — ConflictException "needs at least 1 Basic Pokémon"

- **Síntoma:**
  ```
  MatchmakingStaleRoomIntegrationTest.quickMatch_staleWaitingRoomWithInvalidCreatorDeck_createsNewGame:149
  » Conflict Deck 6 is not playable because it needs at least 1 Basic Pokémon.
  ```
- **Dónde:** CI job de BE, test de integración `MatchmakingStaleRoomIntegrationTest`.
- **Causa raíz:** El deck del joiner (player 2) se construía con 60x `xy1-133` (Fire Energy).
  Fire Energy es `EnergyCardEntity` — no es un Pokémon — por lo que `validatePlayableDeckRules`
  lanza `ConflictException` al no encontrar ningún Basic Pokémon. El error se producía en
  `createGame` (después de que `isDeckPlayable` correctamente descartaba la sala stale),
  no en `joinGame`. El método `isDeckPlayable` y `MatchmakingServiceImpl.quickMatch` funcionaban
  correctamente; el bug era el setup del test.
- **Solución:** En `MatchmakingStaleRoomIntegrationTest`, reemplazar el deck del joiner para
  incluir al menos un Basic Pokémon. Se usó `xy1-1` (Venusaur-EX, subtype Basic) x4 +
  `xy1-133` (Fire Energy) x56:
  ```java
  CardEntity joinerPokemon = cardRepository.findById("xy1-1").orElseThrow();
  CardEntity validCard = cardRepository.findById("xy1-133").orElseThrow();
  List<CardEntity> validCards = new ArrayList<>();
  for (int i = 0; i < 4; i++) validCards.add(joinerPokemon); // dentro del límite de 4 copias
  for (int i = 0; i < 56; i++) validCards.add(validCard);    // Basic Energy: sin límite de copias
  ```
- **Prevención:** Al construir decks de prueba en tests de integración, siempre incluir al menos
  un `PokemonCardEntity` con subtype "Basic" para pasar `validatePlayableDeckRules`. Tener en
  cuenta que `EnergyCardEntity` no cuenta como Basic Pokémon aunque tenga subtype "Basic".
- **Visto:** 2026-06-16.

## 4. Flyway checksum mismatch en migraciones ya aplicadas (V34 / V39)

- **Síntoma:**
  ```
  Caused by: org.flywaydb.core.api.exception.FlywayValidateException: Validate failed: Migrations have failed validation
  Migration checksum mismatch for migration version 34
  -> Applied to database : -981884292
  -> Resolved locally    : -1181784114
  Migration checksum mismatch for migration version 39
  -> Applied to database : -65781908
  -> Resolved locally    : 130729763
  ```
- **Dónde:** arranque de la app Spring Boot (Flyway validate-on-migrate) contra el
  PostgreSQL local en Docker.
- **Causa raíz:** dos migraciones ya aplicadas a la DB local fueron modificadas en Git
  después de su primer `docker compose up`:
  - **V34** (`fix_charizard_deck_and_add_avatar_column.sql`): commit `1536ca8` ("terminado")
    cambió `ADD COLUMN avatar` → `ADD COLUMN IF NOT EXISTS avatar`. Cambio funcional mínimo
    pero suficiente para alterar el checksum.
  - **V39** (`reid_charizard_ex.sql`): commit `1536ca8` eliminó el archivo, luego commit
    `91f110a` lo restauró con comentarios diferentes (sin cambios en el DML real). El
    checksum del archivo restaurado difiere del original aplicado a la DB.
  Flyway regla fundamental: **nunca modificar un script ya aplicado**; toda modificación
  post-aplicación produce checksum mismatch al próximo arranque.
- **Solución** (entorno local — Docker volume descartable):
  ```bash
  docker compose down -v          # destruye contenedor + volume pokemon_data
  docker compose up -d            # recrea la DB limpia
  # verificar que todas las migraciones aplican OK:
  ./mvnw flyway:info -Dflyway.url="jdbc:postgresql://localhost:5432/pokemon_tcg" \
    -Dflyway.user=postgres -Dflyway.password=postgres
  # todas deben mostrar: Success | No
  ```
  Tiempo estimado: ~15 s (postgres healthcheck + Flyway seed completo ≈ 49 migraciones).
- **Alternativa (si el volume NO se puede destruir):** `flyway repair` actualiza el
  checksum en `flyway_schema_history` para que coincida con el archivo local. **Usar solo
  si el contenido SQL ejecutado es idéntico** (mismo efecto, distinta representación).
  Si el SQL real cambió, repair es peligroso — usá `docker compose down -v`.
  ```cmd
  cd BE && mvnw.cmd flyway:repair -Dflyway.url="jdbc:postgresql://localhost:5432/pokemon_tcg" -Dflyway.user=postgres -Dflyway.password=postgres
  ```
- **Prevención:**
  1. **Nunca editar un `.sql` de migración ya committeado** si la DB local ya lo aplicó.
     En su lugar, crear una nueva migración con número siguiente.
  2. Si se detecta un error en una migración antes de hacer push/PR (nadie la aplicó aún),
     se puede editar solo si el volume local se destruye primero.
  3. Para cambios retroactivos que son solo cosméticos (comentarios), evaluar si el
     `repair` es más rápido — pero documentar el motivo explícitamente.
- **Visto:** 2026-06-16, 2026-06-21.

## 6. Duplicate key en cards_pkey al arrancar — CardCatalogSynchronizer

- **Síntoma:**
  ```
  HHH000247: ErrorCode: 0, SQLState: 23505
  ERROR: duplicate key value violates unique constraint "cards_pkey"
    Detail: Key (id)=(bw10-81) already exists.
  Catalog synchronization failed; starting with the local Flyway-seeded cache
  ```
- **Dónde:** log de arranque del BE (`restartedMain`), en `CardCatalogSynchronizer`.
- **Causa raíz:** `CardServiceImpl.saveCard()` llamaba a `cardRepository.save(entity)` sin
  verificar si la carta ya existía en la DB. Las cartas seed de Flyway ya están insertadas;
  cuando el sincronizador intenta re-insertarlas desde la API externa, Postgres lanza
  `unique constraint violation`. El error es capturado como warning y el BE arranca igual
  usando el cache de Flyway, pero la transacción abortada puede dejar el pool de conexiones
  en estado inconsistente según el contexto.
- **Solución:** Se agregó un guard `existsById` al inicio de `saveCard()` para saltear
  cartas que ya existen. Fix en `CardServiceImpl.java`, método `saveCard()`:
  ```java
  private void saveCard(ExternalCardDTO dto) {
      if (cardRepository.existsById(dto.getId())) {
          return;
      }
      // ... resto del método
  }
  ```
- **Prevención:** Todo método de sincronización/seed debe ser idempotente. Usar
  `existsById` o `INSERT ... ON CONFLICT DO NOTHING` antes de insertar.
- **Visto:** 2026-06-27.

## 7. No toolchain found for type jdk — al levantar el Backend

- **Síntoma:**
  ```
  [ERROR] No toolchain found for type jdk
  [ERROR] Cannot find matching toolchain definitions for the following toolchain types:
  jdk [ version='21' ]
  [ERROR] Please make sure you define the required toolchains in your ~/.m2/toolchains.xml file.
  ```
- **Dónde:** `mvn spring-boot:run` (o cualquier goal de Maven) en `BE/`, en el step
  `maven-toolchains-plugin:3.2.0:toolchain`.
- **Causa raíz:** el `BE/pom.xml` usa `maven-toolchains-plugin` exigiendo un JDK 21
  registrado (`<jdk><version>21</version></jdk>`). Este plugin NO usa el Java del `PATH`:
  requiere que cada JDK esté declarado explícitamente en `~/.m2/toolchains.xml`. Ese archivo
  vive en el HOME del usuario, **no en el repo**, así que un clon nuevo no lo trae y el build
  falla aunque Java 21 esté instalado.
- **Solución:** crear `~/.m2/toolchains.xml` apuntando al JDK 21 local. Primero ubicar el
  `jdkHome` (`readlink -f $(which javac)` o `ls /usr/lib/jvm/`), luego:
  ```xml
  <?xml version="1.0" encoding="UTF-8"?>
  <toolchains xmlns="http://maven.apache.org/TOOLCHAINS/1.1.0">
    <toolchain>
      <type>jdk</type>
      <provides>
        <version>21</version>
        <vendor>openjdk</vendor>
      </provides>
      <configuration>
        <jdkHome>/usr/lib/jvm/java-21-openjdk-amd64</jdkHome>
      </configuration>
    </toolchain>
  </toolchains>
  ```
  Ajustá `<jdkHome>` a tu ruta real. Verificar con:
  ```bash
  cd BE && mvn org.apache.maven.plugins:maven-toolchains-plugin:3.2.0:toolchain -q  # exit 0
  ```
- **Prevención:** es config por máquina (one-time setup), no del repo. Cada quien que clone
  el proyecto debe crear su `~/.m2/toolchains.xml` una vez. Si no tenés JDK 21:
  `sudo apt install openjdk-21-jdk` (Debian/Ubuntu/WSL).
- **Visto:** 2026-06-27.

---

## 8. JaCoCo "Unknown block type 73" — fork JVM matado a la fuerza

- **Síntoma:**
  ```
  [ERROR] Surefire is going to kill self fork JVM. The exit has elapsed 30 seconds after System.exit(0).
  [INFO] Tests run: 2932, Failures: 0, Errors: 0, Skipped: 0
  [ERROR] Failed to execute goal org.jacoco:jacoco-maven-plugin:0.8.12:report (report):
          Error while creating report: Unknown block type 73.
  ```
- **Dónde:** `mvn test` (BE), fase de generación del reporte JaCoCo. Los tests pasan; rompe el report.
- **Causa raíz:** los tests terminan OK y el booter de Surefire llama `System.exit(0)`, pero
  algún thread no-daemon (contexto Spring cacheado + Testcontainers/Ryuk de los tests de
  integración) mantiene viva la JVM más de 30s. Surefire entonces la mata a la fuerza
  (`forkedProcessExitTimeoutInSeconds` por defecto = 30). Ese halt forzado interrumpe el
  shutdown hook del agente JaCoCo a mitad de escritura → `target/jacoco.exec` queda truncado.
  Como el agente usa `append=true`, el `.exec` corrupto se arrastra entre corridas. El report
  lee bytes basura y falla con "Unknown block type N" (N = byte ASCII donde esperaba binario).
- **Solución:**
  ```bash
  rm -f BE/target/jacoco.exec     # borrar el exec corrupto (o mvn clean)
  cd BE && mvn test               # vuelve a correr con el timeout ya subido
  ```
  Fix durable ya aplicado en `pom.xml` (surefire-plugin): se subió
  `<forkedProcessExitTimeoutInSeconds>180</forkedProcessExitTimeoutInSeconds>` para que el
  shutdown hook de JaCoCo alcance a hacer flush limpio antes de que Surefire mate el fork.
- **Prevención:** si reaparece pese al timeout, hay un bean con un thread no-daemon que no se
  cierra (executor, broker WS, scheduler). Cerrarlo en `@PreDestroy` o subir más el timeout.
- **Visto:** 2026-06-27.

---

<!-- NUEVAS ENTRADAS: agregar arriba de esta línea, numerando en orden. -->
