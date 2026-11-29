-- V55: Complete the catalog data for bw10-16 (Blastoise, Plasma Blast).
-- V10__seed_bw10_missing_cards.sql only seeded it as a stub (base `cards`
-- row + `pokemon_cards (id, hp, evolves_from)`), with no types/subtypes/
-- weaknesses/retreat_costs/attacks/attack_costs — the same gap already
-- fixed for the Batch 01 candidates in V25. Found in manual playtesting:
-- the card was drawn as an opening Active Pokemon and the engine reported
-- "Este Pokémon no tiene ataques" because the `attacks` table had no rows
-- for it, even though EffectRegistryFactory already registers its Hydro
-- Pump effect and ability text is correctly rendered from the FE's static
-- card JSON (printed-card image/text, unrelated to this gap).
--
-- Source of truth for printed text: pokemontcg.io card bw10-16
-- (https://api.pokemontcg.io/v2/cards/bw10-16), matching FE/public/bw10.json.

-- ============================================================
-- 1. POKEMON TYPE
-- ============================================================
INSERT INTO pokemon_types (pokemon_id, type)
SELECT 'bw10-16', 'Water'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_types WHERE pokemon_id = 'bw10-16');

-- ============================================================
-- 2. POKEMON SUBTYPE (Stage 2)
-- ============================================================
INSERT INTO pokemon_subtypes (pokemon_id, subtype)
SELECT 'bw10-16', 'Stage 2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_subtypes WHERE pokemon_id = 'bw10-16');

-- ============================================================
-- 3. WEAKNESS (Grass x2)
-- ============================================================
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount)
SELECT 'bw10-16', 'Grass', '×2'
WHERE NOT EXISTS (SELECT 1 FROM pokemon_weaknesses WHERE pokemon_id = 'bw10-16');

-- (No resistance — bw10-16 prints no Resistance line.)

-- ============================================================
-- 4. RETREAT COST (4x Colorless)
-- ============================================================
INSERT INTO pokemon_retreat_costs (pokemon_id, cost)
SELECT 'bw10-16', c.cost
FROM (VALUES ('Colorless'), ('Colorless'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE NOT EXISTS (SELECT 1 FROM pokemon_retreat_costs WHERE pokemon_id = 'bw10-16');

-- ============================================================
-- 5. ATTACK — Hydro Pump [C][C][C][C] 60+
--    "Does 10 more damage for each Water Energy attached to this Pokémon."
-- ============================================================
INSERT INTO attacks (name, damage, text, pokemon_id)
SELECT 'Hydro Pump', '60+',
       'Does 10 more damage for each Water Energy attached to this Pokémon.',
       'bw10-16'
WHERE NOT EXISTS (SELECT 1 FROM attacks WHERE pokemon_id = 'bw10-16' AND name = 'Hydro Pump');

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, c.cost
FROM attacks a, (VALUES ('Colorless'), ('Colorless'), ('Colorless'), ('Colorless')) AS c(cost)
WHERE a.pokemon_id = 'bw10-16' AND a.name = 'Hydro Pump'
  AND NOT EXISTS (SELECT 1 FROM attack_costs WHERE attack_id = a.id);
