-- V16: Add surrogate PK to attack_costs and remove duplicate rows
--
-- WHY: attack_costs was created in V1 without a primary key. V3 re-inserted all cost
-- rows that V1 originally seeded (V1 was edited after Flyway had already applied it).
-- On a database built from the current migration files (V1 + V3 both applied), every
-- (attack_id, cost) pair appears twice, doubling the cost array for every attack.
-- On the live dev/prod DB the rows exist once (only V3 ran them), so the dedup is a
-- no-op there but is necessary for reproducible fresh installs.
--
-- IMPORTANT: repeated cost symbols are VALID (e.g., [Fire, Fire, Fire] for a 3-energy
-- attack). We cannot simply deduplicate on (attack_id, cost) alone. Instead we:
--   1. Add a BIGSERIAL surrogate PK so rows become addressable.
--   2. Within each (attack_id, cost) group, count how many times V3 inserted that
--      pair. Because V1 and V3 contain identical INSERT statements, a doubled DB has
--      exactly 2N rows for a group that should have N rows. We keep the N rows with
--      the lowest id values and delete the rest.
--   3. The kept count per (attack_id, cost) pair is CEIL(total / 2), which equals N
--      whether the DB has N (live) or 2N (fresh-install) rows for that pair.

-- Step 1: add the surrogate PK (idempotent: column may not exist yet).
ALTER TABLE attack_costs ADD COLUMN IF NOT EXISTS id BIGSERIAL PRIMARY KEY;

-- Step 2: delete the "upper half" of any duplicated (attack_id, cost) group.
-- ROW_NUMBER() within each group ordered by id gives each duplicate a rank.
-- We keep rows whose rank <= CEIL(count_in_group / 2.0), deleting the higher-ranked
-- copies introduced by the redundant V1/V3 double-seed.
DELETE FROM attack_costs
WHERE id IN (
    SELECT id
    FROM (
        SELECT id,
               ROW_NUMBER() OVER (PARTITION BY attack_id, cost ORDER BY id) AS rn,
               COUNT(*)     OVER (PARTITION BY attack_id, cost)             AS total
        FROM attack_costs
    ) ranked
    WHERE rn > CEIL(total / 2.0)
);
