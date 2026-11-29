-- V5: Minimal Plasma Blast (bw10) ACE SPEC seed for deck validation.
-- RF-02/RF-04 require exactly one ACE SPEC card per valid deck.

INSERT INTO cards (id, name, supertype, rarity, set_name, set_code, artist, image_url) VALUES
    ('bw10-92', 'G Booster', 'Trainer', 'Rare ACE', 'Plasma Blast', 'bw10', '5ban Graphics', 'https://images.pokemontcg.io/bw10/92_hires.png'),
    ('bw10-93', 'G Scope', 'Trainer', 'Rare ACE', 'Plasma Blast', 'bw10', '5ban Graphics', 'https://images.pokemontcg.io/bw10/93_hires.png'),
    ('bw10-94', 'Master Ball', 'Trainer', 'Rare ACE', 'Plasma Blast', 'bw10', '5ban Graphics', 'https://images.pokemontcg.io/bw10/94_hires.png'),
    ('bw10-95', 'Scoop Up Cyclone', 'Trainer', 'Rare ACE', 'Plasma Blast', 'bw10', '5ban Graphics', 'https://images.pokemontcg.io/bw10/95_hires.png')
ON CONFLICT (id) DO NOTHING;

INSERT INTO trainer_cards (id) VALUES
    ('bw10-92'),
    ('bw10-93'),
    ('bw10-94'),
    ('bw10-95')
ON CONFLICT (id) DO NOTHING;

INSERT INTO trainer_subtypes (trainer_id, subtype)
SELECT trainer_id, subtype
FROM (VALUES
    ('bw10-92', 'Pokemon Tool'),
    ('bw10-92', 'ACE SPEC'),
    ('bw10-92', 'Team Plasma'),
    ('bw10-93', 'Pokemon Tool'),
    ('bw10-93', 'ACE SPEC'),
    ('bw10-93', 'Team Plasma'),
    ('bw10-94', 'Item'),
    ('bw10-94', 'ACE SPEC'),
    ('bw10-95', 'Item'),
    ('bw10-95', 'ACE SPEC')
) AS seeded(trainer_id, subtype)
WHERE NOT EXISTS (
    SELECT 1
    FROM trainer_subtypes existing
    WHERE existing.trainer_id = seeded.trainer_id
      AND existing.subtype = seeded.subtype
);

INSERT INTO trainer_rules (trainer_id, rule)
SELECT trainer_id, rule
FROM (VALUES
    ('bw10-92', 'Attach a Pokemon Tool to 1 of your Pokemon that does not already have a Pokemon Tool attached to it.'),
    ('bw10-92', 'The Genesect-EX this card is attached to can also use the attack on this card.'),
    ('bw10-92', 'You may play as many Item cards as you like during your turn before your attack.'),
    ('bw10-92', 'You cannot have more than 1 ACE SPEC card in your deck.'),
    ('bw10-93', 'Attach a Pokemon Tool to 1 of your Pokemon that does not already have a Pokemon Tool attached to it.'),
    ('bw10-93', 'The Genesect-EX this card is attached to can also use the attack on this card.'),
    ('bw10-93', 'You may play as many Item cards as you like during your turn before your attack.'),
    ('bw10-93', 'You cannot have more than 1 ACE SPEC card in your deck.'),
    ('bw10-94', 'Search your deck for a Pokemon, reveal it, and put it into your hand. Shuffle your deck afterward.'),
    ('bw10-94', 'You may play as many Item cards as you like during your turn before your attack.'),
    ('bw10-94', 'You cannot have more than 1 ACE SPEC card in your deck.'),
    ('bw10-95', 'Put 1 of your Pokemon and all cards attached to it into your hand.'),
    ('bw10-95', 'You may play as many Item cards as you like during your turn before your attack.'),
    ('bw10-95', 'You cannot have more than 1 ACE SPEC card in your deck.')
) AS seeded(trainer_id, rule)
WHERE NOT EXISTS (
    SELECT 1
    FROM trainer_rules existing
    WHERE existing.trainer_id = seeded.trainer_id
      AND existing.rule = seeded.rule
);
