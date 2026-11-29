-- V13: Add Switch (T3), Lysandre (T4), and Pokémon Catcher (T4) to the XY1 catalog.
-- These trainers were missing from V2; IDs use the xy1-147..149 range to avoid conflicts.

INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url) VALUES
    ('xy1-147', 'Switch',           'Trainer', 'Common',   'XY', 'xy1', 'Ryo Ueda',    'https://images.pokemontcg.io/xy1/147_hires.png'),
    ('xy1-148', 'Lysandre',         'Trainer', 'Rare',     'XY', 'xy1', 'Yusuke Ohmura', 'https://images.pokemontcg.io/xy1/148_hires.png'),
    ('xy1-149', 'Pokémon Catcher',  'Trainer', 'Uncommon', 'XY', 'xy1', '5ban Graphics', 'https://images.pokemontcg.io/xy1/149_hires.png')
ON CONFLICT (id) DO NOTHING;

INSERT INTO trainer_cards (id) VALUES
    ('xy1-147'),
    ('xy1-148'),
    ('xy1-149')
ON CONFLICT (id) DO NOTHING;

INSERT INTO trainer_subtypes (trainer_id, subtype)
SELECT trainer_id, subtype
FROM (VALUES
    ('xy1-147', 'Item'),
    ('xy1-148', 'Supporter'),
    ('xy1-149', 'Item')
) AS seeded(trainer_id, subtype)
WHERE NOT EXISTS (
    SELECT 1 FROM trainer_subtypes e
    WHERE e.trainer_id = seeded.trainer_id AND e.subtype = seeded.subtype
);

INSERT INTO trainer_rules (trainer_id, rule)
SELECT trainer_id, rule
FROM (VALUES
    ('xy1-147', 'Move 1 of your Benched Pokémon to your Active Pokémon spot. Move your Active Pokémon to your Bench.'),
    ('xy1-147', 'You may play as many Item cards as you like during your turn (before your attack).'),
    ('xy1-148', 'Switch 1 of your opponent''s Benched Pokémon with his or her Active Pokémon.'),
    ('xy1-148', 'You may play only 1 Supporter card during your turn (before your attack).'),
    ('xy1-149', 'Flip a coin. If heads, switch 1 of your opponent''s Benched Pokémon with his or her Active Pokémon.'),
    ('xy1-149', 'You may play as many Item cards as you like during your turn (before your attack).')
) AS seeded(trainer_id, rule)
WHERE NOT EXISTS (
    SELECT 1 FROM trainer_rules e
    WHERE e.trainer_id = seeded.trainer_id AND e.rule = seeded.rule
);
