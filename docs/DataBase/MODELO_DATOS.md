# Modelo de Datos (vigente)

> Esquema **actual** del proyecto sobre **PostgreSQL + Flyway**. Para el esquema inicial histórico
> (H2, Fase 1) ver [`schema_design.md`](./schema_design.md). La **fuente de verdad** del esquema
> son siempre las migraciones en
> [`BE/src/main/resources/db/migration/`](../../BE/src/main/resources/db/migration/).
>
> Volver al [Índice de Documentación](../INDICE_DOCUMENTACION.md).

---

## 1. Principio rector

> **PostgreSQL es la única fuente de verdad.** No hay lógica de negocio en el frontend
> (ver [`CLAUDE.md`](../../CLAUDE.md)).

El modelo se materializa por capas: `entities/` (JPA) ↔ tablas creadas y pobladas por Flyway.
Las entidades viven en
[`BE/src/main/java/ar/edu/utn/frc/tup/piii/entities/`](../../BE/src/main/java/ar/edu/utn/frc/tup/piii/entities/).

## 2. Grupos de entidades

### 2.1 Catálogo de cartas
Herencia: `CardEntity` es la base; las especializaciones comparten el mismo `id` (proveniente de pokemontcg.io).

| Entidad | Rol |
|---------|-----|
| `CardEntity` | Datos comunes: nombre, supertype, rareza, set, artista, imagen |
| `PokemonCardEntity` | HP, tipos, evoluciona-de, stage |
| `TrainerCardEntity` | Cartas de entrenador |
| `EnergyCardEntity` | Cartas de energía |
| `AttackEntity` | Ataques (nombre, costo, daño) asociados a un Pokémon |
| `AbilityEntity` | Habilidades de Pokémon |
| `WeaknessResistanceEntity` | Debilidades / resistencias por tipo |

### 2.2 Mazos
| Entidad | Rol |
|---------|-----|
| `DeckEntity` | Mazo de un jugador (incluye `is_public`) |
| — `deck_card` | Relación mazo↔carta con posición y cantidad (ver V4, V42) |

### 2.3 Jugadores e identidad
| Entidad | Rol |
|---------|-----|
| `PlayerEntity` | Jugador: credenciales, avatar, monedas |
| `UserSessionEntity` | Sesiones de usuario (auth/OTP) |
| `PlayerCardEntity` | Colección de cartas que posee un jugador |
| `PlayerInventoryItemEntity` | Ítems de inventario del jugador |

### 2.4 Partidas (runtime del juego)
| Entidad | Rol |
|---------|-----|
| `GameEntity` | Partida: estado, versión (lock optimista), código de sala |
| `GamePlayerEntity` | Participación de un jugador en una partida |
| `GameActionLogEntity` | Bitácora de acciones (auditoría/replay) |

### 2.5 Progresión y cosméticos
| Entidad | Rol |
|---------|-----|
| `BattlePassProgressEntity`, `BattlePassQuestEntity`, `BattlePassRewardClaimEntity`, `BattlePassActionEventEntity` | Sistema de Battle Pass (ver V46) |
| `AchievementEntity`, `PlayerAchievementEntity` | Logros (ver V38) |
| `PetCatalogEntity`, `PlayerPetEntity` | Mascotas (ver V37) |

## 3. Flujo de migraciones (Flyway)

- **Convención de nombres:** `V<n>__<descripcion_snake_case>.sql`. El número define el **orden de
  ejecución**; el doble guion bajo separa versión de descripción.
- **Ejecución:** Flyway corre automáticamente al levantar Spring Boot (`spring.flyway.enabled=true`),
  aplicando en orden las migraciones aún no registradas en `flyway_schema_history`.
- **Inmutabilidad:** una migración ya aplicada **no se edita** — Flyway valida su checksum. Para
  corregir, se agrega una migración nueva.
- **Una migración = un cambio acotado.** Mezclar cambios no relacionados dificulta el rollback mental.
- **Seeds vs. esquema:** hay migraciones de **esquema** (crean/alteran tablas) y de **seed** (pueblan
  catálogo de cartas y mazos starter). Los seeds usan `ON CONFLICT DO NOTHING` cuando aplica.

### 3.1 Lección aprendida: renumerar ≠ deduplicar

Un conflicto de versión Flyway **no** se resuelve renumerando la migración y dejando la vieja viva:
eso produce **dos migraciones con el mismo contenido** que, sobre una base limpia (CI), provocan una
violación de PK → la migración falla → el `ApplicationContext` de Spring no levanta → **cascada de
errores en todos los tests de integración**. Si el contenido ya está aplicado por otra migración, la
duplicada **se elimina**, no se renombra. Ver detalle del modo de falla en [`../TESTING.md`](../TESTING.md).

## 4. Cómo inspeccionar el esquema real

```bash
# Listar migraciones en orden:
ls BE/src/main/resources/db/migration/ | sort -V

# Ver una tabla concreta: buscar su CREATE/ALTER en las migraciones
rg "CREATE TABLE|ALTER TABLE" BE/src/main/resources/db/migration/
```
