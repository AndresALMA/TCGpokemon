-- V39: Re-id Charizard-EX to 'xy1-11-ex' and restore 'xy1-11' as Simisage

-- 1. Insert new card 'xy1-11-ex' representing 'Charizard-EX' as a custom card
INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url)
VALUES ('xy1-11-ex', 'Charizard-EX', 'Pokémon', 'Rare Holo EX', 'XY', 'xy1', '5ban Graphics', 'https://images.pokemontcg.io/xy1/11_hq.png');

INSERT INTO pokemon_cards (id, hp, evolves_from)
VALUES ('xy1-11-ex', 180, NULL);

-- 2. Revert 'xy1-11' to Simisage in the cards table
UPDATE cards
SET name = 'Simisage',
    supertype = 'Pokémon',
    rarity = 'Rare',
    set_name = 'XY',
    set_code = 'xy1',
    artist = 'Shigenori Negishi',
    image_url = 'https://images.pokemontcg.io/xy1/11_hq.png'
WHERE id = 'xy1-11';

UPDATE pokemon_cards
SET hp = 90,
    evolves_from = 'Pansage'
WHERE id = 'xy1-11';

-- 3. Separate type, subtype, retreat cost, weakness, and resistance data
DELETE FROM pokemon_types WHERE pokemon_id IN ('xy1-11', 'xy1-11-ex');
INSERT INTO pokemon_types (pokemon_id, type) VALUES ('xy1-11', 'Grass');
INSERT INTO pokemon_types (pokemon_id, type) VALUES ('xy1-11-ex', 'Fire');

DELETE FROM pokemon_subtypes WHERE pokemon_id IN ('xy1-11', 'xy1-11-ex');
INSERT INTO pokemon_subtypes (pokemon_id, subtype) VALUES ('xy1-11', 'Stage 1');
INSERT INTO pokemon_subtypes (pokemon_id, subtype) VALUES ('xy1-11-ex', 'Basic');
INSERT INTO pokemon_subtypes (pokemon_id, subtype) VALUES ('xy1-11-ex', 'EX');

DELETE FROM pokemon_retreat_costs WHERE pokemon_id IN ('xy1-11', 'xy1-11-ex');
INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES ('xy1-11', 'Colorless');
INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES ('xy1-11-ex', 'Colorless');
INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES ('xy1-11-ex', 'Colorless');
INSERT INTO pokemon_retreat_costs (pokemon_id, cost) VALUES ('xy1-11-ex', 'Colorless');

DELETE FROM pokemon_weaknesses WHERE pokemon_id IN ('xy1-11', 'xy1-11-ex');
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount) VALUES ('xy1-11', 'Fire', '×2');
INSERT INTO pokemon_weaknesses (pokemon_id, type, amount) VALUES ('xy1-11-ex', 'Water', '×2');

DELETE FROM pokemon_resistances WHERE pokemon_id IN ('xy1-11', 'xy1-11-ex');

-- 4. Move Charizard-EX attacks from xy1-11 to xy1-11-ex
UPDATE attacks
SET pokemon_id = 'xy1-11-ex'
WHERE pokemon_id = 'xy1-11' AND name IN ('Combustion Blast', 'Wild Blaze');

-- 5. Update starter deck references
UPDATE deck_cards
SET card_id = 'xy1-11-ex'
WHERE card_id = 'xy1-11'
  AND deck_id IN (SELECT id FROM decks WHERE name = 'Charizard EX Fire');
