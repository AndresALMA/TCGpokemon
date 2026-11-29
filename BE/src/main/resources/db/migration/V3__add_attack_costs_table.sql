-- V3: Add attack_costs table + populate from xy1 API data

CREATE TABLE IF NOT EXISTS attack_costs (
    attack_id BIGINT REFERENCES attacks(id) ON DELETE CASCADE,
    cost      VARCHAR(100)
);

-- ============================================================
-- 11. ATTACK COSTS
-- ============================================================
INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-1';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Crisis Vine' AND a.pokemon_id = 'xy1-2';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Crisis Vine' AND a.pokemon_id = 'xy1-2';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Crisis Vine' AND a.pokemon_id = 'xy1-2';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Crisis Vine' AND a.pokemon_id = 'xy1-2';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Leaf Munch' AND a.pokemon_id = 'xy1-3';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Harden' AND a.pokemon_id = 'xy1-4';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Poison Jab' AND a.pokemon_id = 'xy1-5';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Flash Needle' AND a.pokemon_id = 'xy1-5';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Flash Needle' AND a.pokemon_id = 'xy1-5';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Spinning Attack' AND a.pokemon_id = 'xy1-6';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Spinning Attack' AND a.pokemon_id = 'xy1-6';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-7';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Mach Punch' AND a.pokemon_id = 'xy1-7';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Mach Punch' AND a.pokemon_id = 'xy1-7';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Luring Glow' AND a.pokemon_id = 'xy1-8';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Signal Beam' AND a.pokemon_id = 'xy1-8';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Signal Beam' AND a.pokemon_id = 'xy1-8';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Pheromotion' AND a.pokemon_id = 'xy1-9';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Quick Attack' AND a.pokemon_id = 'xy1-9';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Quick Attack' AND a.pokemon_id = 'xy1-9';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Vine Whip' AND a.pokemon_id = 'xy1-10';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Leech Seed' AND a.pokemon_id = 'xy1-10';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Leech Seed' AND a.pokemon_id = 'xy1-10';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Torment' AND a.pokemon_id = 'xy1-11';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-11';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-11';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-11';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Pin Missile' AND a.pokemon_id = 'xy1-12';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Scrunch' AND a.pokemon_id = 'xy1-13';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Wood Hammer' AND a.pokemon_id = 'xy1-13';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Wood Hammer' AND a.pokemon_id = 'xy1-13';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wood Hammer' AND a.pokemon_id = 'xy1-13';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Touchdown' AND a.pokemon_id = 'xy1-14';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Touchdown' AND a.pokemon_id = 'xy1-14';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Touchdown' AND a.pokemon_id = 'xy1-14';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Touchdown' AND a.pokemon_id = 'xy1-14';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bug Bite' AND a.pokemon_id = 'xy1-15';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bug Bite' AND a.pokemon_id = 'xy1-16';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Stun Spore' AND a.pokemon_id = 'xy1-16';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Stun Spore' AND a.pokemon_id = 'xy1-16';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Stun Spore' AND a.pokemon_id = 'xy1-16';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Conversion Powder' AND a.pokemon_id = 'xy1-17';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Colorful Wind' AND a.pokemon_id = 'xy1-17';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Colorful Wind' AND a.pokemon_id = 'xy1-17';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Colorful Wind' AND a.pokemon_id = 'xy1-17';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Lead' AND a.pokemon_id = 'xy1-18';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-18';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-18';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-18';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Lead' AND a.pokemon_id = 'xy1-19';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Charge Dash' AND a.pokemon_id = 'xy1-19';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Charge Dash' AND a.pokemon_id = 'xy1-19';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Charge Dash' AND a.pokemon_id = 'xy1-19';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-20';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-20';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-20';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Magma Mantle' AND a.pokemon_id = 'xy1-21';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Magma Mantle' AND a.pokemon_id = 'xy1-21';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Heat Blast' AND a.pokemon_id = 'xy1-21';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Heat Blast' AND a.pokemon_id = 'xy1-21';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Heat Blast' AND a.pokemon_id = 'xy1-21';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Live Coal' AND a.pokemon_id = 'xy1-22';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Fireworks' AND a.pokemon_id = 'xy1-22';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fireworks' AND a.pokemon_id = 'xy1-22';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Yawn' AND a.pokemon_id = 'xy1-23';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-23';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-23';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flamethrower' AND a.pokemon_id = 'xy1-23';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Will-O-Wisp' AND a.pokemon_id = 'xy1-24';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Clairvoyant Eye' AND a.pokemon_id = 'xy1-25';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Fire Tail Slap' AND a.pokemon_id = 'xy1-25';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fire Tail Slap' AND a.pokemon_id = 'xy1-25';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Blaze Ball' AND a.pokemon_id = 'xy1-26';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Blaze Ball' AND a.pokemon_id = 'xy1-26';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Blaze Ball' AND a.pokemon_id = 'xy1-26';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flame Charge' AND a.pokemon_id = 'xy1-27';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Fire Wing' AND a.pokemon_id = 'xy1-27';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fire Wing' AND a.pokemon_id = 'xy1-27';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Devastating Wind' AND a.pokemon_id = 'xy1-28';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Flare Blitz' AND a.pokemon_id = 'xy1-28';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fire' FROM attacks a
WHERE a.name = 'Flare Blitz' AND a.pokemon_id = 'xy1-28';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rapid Spin' AND a.pokemon_id = 'xy1-29';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rapid Spin' AND a.pokemon_id = 'xy1-29';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-29';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-29';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-29';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Hydro Bombard' AND a.pokemon_id = 'xy1-30';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Hydro Bombard' AND a.pokemon_id = 'xy1-30';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Hydro Bombard' AND a.pokemon_id = 'xy1-30';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Rain Splash' AND a.pokemon_id = 'xy1-31';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rain Splash' AND a.pokemon_id = 'xy1-31';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Clamp Crush' AND a.pokemon_id = 'xy1-32';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Clamp Crush' AND a.pokemon_id = 'xy1-32';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Spike Cannon' AND a.pokemon_id = 'xy1-32';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Spike Cannon' AND a.pokemon_id = 'xy1-32';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Spike Cannon' AND a.pokemon_id = 'xy1-32';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Reckless Charge' AND a.pokemon_id = 'xy1-33';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Reckless Charge' AND a.pokemon_id = 'xy1-33';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Recover' AND a.pokemon_id = 'xy1-34';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Core Splash' AND a.pokemon_id = 'xy1-34';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Core Splash' AND a.pokemon_id = 'xy1-34';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Core Splash' AND a.pokemon_id = 'xy1-34';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Seafaring' AND a.pokemon_id = 'xy1-35';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hydro Pump' AND a.pokemon_id = 'xy1-35';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hydro Pump' AND a.pokemon_id = 'xy1-35';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Refresh' AND a.pokemon_id = 'xy1-36';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Spiny Rush' AND a.pokemon_id = 'xy1-36';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Spiny Rush' AND a.pokemon_id = 'xy1-36';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Wave Splash' AND a.pokemon_id = 'xy1-37';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Water Splash' AND a.pokemon_id = 'xy1-37';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Water Splash' AND a.pokemon_id = 'xy1-37';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Recycle' AND a.pokemon_id = 'xy1-38';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Surf' AND a.pokemon_id = 'xy1-38';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Surf' AND a.pokemon_id = 'xy1-38';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Surf' AND a.pokemon_id = 'xy1-38';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Bounce' AND a.pokemon_id = 'xy1-39';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Lick' AND a.pokemon_id = 'xy1-40';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Lick' AND a.pokemon_id = 'xy1-40';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Mist Slash' AND a.pokemon_id = 'xy1-41';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Nuzzle' AND a.pokemon_id = 'xy1-42';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Quick Attack' AND a.pokemon_id = 'xy1-42';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Quick Attack' AND a.pokemon_id = 'xy1-42';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Circle Circuit' AND a.pokemon_id = 'xy1-43';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Circle Circuit' AND a.pokemon_id = 'xy1-43';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Lightning' FROM attacks a
WHERE a.name = 'Thunderbolt' AND a.pokemon_id = 'xy1-43';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Lightning' FROM attacks a
WHERE a.name = 'Thunderbolt' AND a.pokemon_id = 'xy1-43';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Thunderbolt' AND a.pokemon_id = 'xy1-43';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rollout' AND a.pokemon_id = 'xy1-44';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Lightning' FROM attacks a
WHERE a.name = 'Eerie Impulse' AND a.pokemon_id = 'xy1-45';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rollout' AND a.pokemon_id = 'xy1-45';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rollout' AND a.pokemon_id = 'xy1-45';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Glide' AND a.pokemon_id = 'xy1-46';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Lightning' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-46';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-46';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-46';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-47';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-47';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Gastro Acid' AND a.pokemon_id = 'xy1-48';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Poison Jab' AND a.pokemon_id = 'xy1-48';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Jab' AND a.pokemon_id = 'xy1-48';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Jab' AND a.pokemon_id = 'xy1-48';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Splash' AND a.pokemon_id = 'xy1-49';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Tricky Steps' AND a.pokemon_id = 'xy1-50';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tricky Steps' AND a.pokemon_id = 'xy1-50';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Psybeam' AND a.pokemon_id = 'xy1-50';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Psybeam' AND a.pokemon_id = 'xy1-50';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Psybeam' AND a.pokemon_id = 'xy1-50';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Poison Sting' AND a.pokemon_id = 'xy1-51';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Sting' AND a.pokemon_id = 'xy1-51';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Continuous Tumble' AND a.pokemon_id = 'xy1-52';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Continuous Tumble' AND a.pokemon_id = 'xy1-52';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Random Peck' AND a.pokemon_id = 'xy1-53';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Poison Ring' AND a.pokemon_id = 'xy1-53';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Ring' AND a.pokemon_id = 'xy1-53';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Ring' AND a.pokemon_id = 'xy1-53';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Ring' AND a.pokemon_id = 'xy1-53';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Astonish' AND a.pokemon_id = 'xy1-54';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Hook' AND a.pokemon_id = 'xy1-54';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hook' AND a.pokemon_id = 'xy1-54';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hook' AND a.pokemon_id = 'xy1-54';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Tree Slam' AND a.pokemon_id = 'xy1-55';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tree Slam' AND a.pokemon_id = 'xy1-55';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tree Slam' AND a.pokemon_id = 'xy1-55';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Confuse Ray' AND a.pokemon_id = 'xy1-56';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Eerie Voice' AND a.pokemon_id = 'xy1-57';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Spirit Scream' AND a.pokemon_id = 'xy1-57';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Psychic' FROM attacks a
WHERE a.name = 'Spirit Scream' AND a.pokemon_id = 'xy1-57';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Mine' AND a.pokemon_id = 'xy1-58';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Mud-Slap' AND a.pokemon_id = 'xy1-58';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Mud-Slap' AND a.pokemon_id = 'xy1-58';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Earthquake' AND a.pokemon_id = 'xy1-59';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Rock Tumble' AND a.pokemon_id = 'xy1-59';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rock Tumble' AND a.pokemon_id = 'xy1-59';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rock Tumble' AND a.pokemon_id = 'xy1-59';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Dig Out' AND a.pokemon_id = 'xy1-60';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-60';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-60';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-60';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Horn Drill' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Mad Mountain' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Mad Mountain' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Mad Mountain' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Mad Mountain' AND a.pokemon_id = 'xy1-61';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Rock Black' AND a.pokemon_id = 'xy1-62';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Rock Wrecker' AND a.pokemon_id = 'xy1-62';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Rock Wrecker' AND a.pokemon_id = 'xy1-62';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rock Wrecker' AND a.pokemon_id = 'xy1-62';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rock Wrecker' AND a.pokemon_id = 'xy1-62';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Draw' AND a.pokemon_id = 'xy1-63';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Moonblast' AND a.pokemon_id = 'xy1-63';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Moonblast' AND a.pokemon_id = 'xy1-63';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Cosmic Spin' AND a.pokemon_id = 'xy1-64';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-64';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-64';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Solar Beam' AND a.pokemon_id = 'xy1-64';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Pummel' AND a.pokemon_id = 'xy1-65';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Pummel' AND a.pokemon_id = 'xy1-65';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Pummel' AND a.pokemon_id = 'xy1-66';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Pummel' AND a.pokemon_id = 'xy1-66';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Hammer Arm' AND a.pokemon_id = 'xy1-66';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Hammer Arm' AND a.pokemon_id = 'xy1-66';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hammer Arm' AND a.pokemon_id = 'xy1-66';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Wake-Up Slap' AND a.pokemon_id = 'xy1-67';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Dynamic Punch' AND a.pokemon_id = 'xy1-67';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fighting' FROM attacks a
WHERE a.name = 'Dynamic Punch' AND a.pokemon_id = 'xy1-67';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dynamic Punch' AND a.pokemon_id = 'xy1-67';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Filch' AND a.pokemon_id = 'xy1-68';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Rip Claw' AND a.pokemon_id = 'xy1-68';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rip Claw' AND a.pokemon_id = 'xy1-68';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Ram' AND a.pokemon_id = 'xy1-69';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Ram' AND a.pokemon_id = 'xy1-69';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-69';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-69';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-69';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Crunch' AND a.pokemon_id = 'xy1-70';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Crunch' AND a.pokemon_id = 'xy1-70';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-70';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-70';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Darkness Fang' AND a.pokemon_id = 'xy1-70';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Bother' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bother' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bother' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Knock Back' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Knock Back' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Knock Back' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Knock Back' AND a.pokemon_id = 'xy1-71';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Scratch' AND a.pokemon_id = 'xy1-72';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Nasty Plot' AND a.pokemon_id = 'xy1-72';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Nasty Plot' AND a.pokemon_id = 'xy1-72';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Corner' AND a.pokemon_id = 'xy1-73';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Night Claw' AND a.pokemon_id = 'xy1-73';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Night Claw' AND a.pokemon_id = 'xy1-73';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Night Claw' AND a.pokemon_id = 'xy1-73';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Confusion Wave' AND a.pokemon_id = 'xy1-74';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-75';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Puncture' AND a.pokemon_id = 'xy1-75';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Puncture' AND a.pokemon_id = 'xy1-75';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Mental Trash' AND a.pokemon_id = 'xy1-76';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Distortion Beam' AND a.pokemon_id = 'xy1-76';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Distortion Beam' AND a.pokemon_id = 'xy1-76';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Distortion Beam' AND a.pokemon_id = 'xy1-76';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Mental Panic' AND a.pokemon_id = 'xy1-77';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Puncture' AND a.pokemon_id = 'xy1-77';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Puncture' AND a.pokemon_id = 'xy1-77';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Puncture' AND a.pokemon_id = 'xy1-77';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Oblivion Wing' AND a.pokemon_id = 'xy1-78';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Blade' AND a.pokemon_id = 'xy1-78';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Darkness Blade' AND a.pokemon_id = 'xy1-78';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Darkness Blade' AND a.pokemon_id = 'xy1-78';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Evil Ball' AND a.pokemon_id = 'xy1-79';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Evil Ball' AND a.pokemon_id = 'xy1-79';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-79';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-79';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-79';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Joust' AND a.pokemon_id = 'xy1-80';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Joust' AND a.pokemon_id = 'xy1-80';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-80';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-80';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-80';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Cut Down' AND a.pokemon_id = 'xy1-81';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Metal Claw' AND a.pokemon_id = 'xy1-81';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Metal Claw' AND a.pokemon_id = 'xy1-81';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Metal Sound' AND a.pokemon_id = 'xy1-82';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Metal Wallop' AND a.pokemon_id = 'xy1-82';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Metal Wallop' AND a.pokemon_id = 'xy1-82';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Pierce' AND a.pokemon_id = 'xy1-83';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Dual Blades' AND a.pokemon_id = 'xy1-84';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dual Blades' AND a.pokemon_id = 'xy1-84';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Buster Swing' AND a.pokemon_id = 'xy1-85';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Buster Swing' AND a.pokemon_id = 'xy1-85';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Buster Swing' AND a.pokemon_id = 'xy1-85';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Buster Swing' AND a.pokemon_id = 'xy1-85';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'King''s Shield' AND a.pokemon_id = 'xy1-86';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'King''s Shield' AND a.pokemon_id = 'xy1-86';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'King''s Shield' AND a.pokemon_id = 'xy1-86';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'King''s Shield' AND a.pokemon_id = 'xy1-86';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rollout' AND a.pokemon_id = 'xy1-87';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Heartfelt Song' AND a.pokemon_id = 'xy1-87';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Body Slam' AND a.pokemon_id = 'xy1-88';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Body Slam' AND a.pokemon_id = 'xy1-88';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Gather Energy' AND a.pokemon_id = 'xy1-89';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Hocus Pinkus' AND a.pokemon_id = 'xy1-89';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hocus Pinkus' AND a.pokemon_id = 'xy1-89';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hocus Pinkus' AND a.pokemon_id = 'xy1-89';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Balloon Barrage' AND a.pokemon_id = 'xy1-90';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Double-Edge' AND a.pokemon_id = 'xy1-90';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Double-Edge' AND a.pokemon_id = 'xy1-90';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double-Edge' AND a.pokemon_id = 'xy1-90';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Massage' AND a.pokemon_id = 'xy1-91';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Massage' AND a.pokemon_id = 'xy1-91';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Slap Down' AND a.pokemon_id = 'xy1-91';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Slap Down' AND a.pokemon_id = 'xy1-91';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Slap Down' AND a.pokemon_id = 'xy1-91';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Sweet Scent' AND a.pokemon_id = 'xy1-92';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flop' AND a.pokemon_id = 'xy1-92';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Flop' AND a.pokemon_id = 'xy1-92';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Fairy Wind' AND a.pokemon_id = 'xy1-93';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Fairy Wind' AND a.pokemon_id = 'xy1-93';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fairy Wind' AND a.pokemon_id = 'xy1-93';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-94';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Fairy Wind' AND a.pokemon_id = 'xy1-94';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fairy Wind' AND a.pokemon_id = 'xy1-94';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Draining Kiss' AND a.pokemon_id = 'xy1-95';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Draining Kiss' AND a.pokemon_id = 'xy1-95';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Geomancy' AND a.pokemon_id = 'xy1-96';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Rainbow Spear' AND a.pokemon_id = 'xy1-96';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Rainbow Spear' AND a.pokemon_id = 'xy1-96';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rainbow Spear' AND a.pokemon_id = 'xy1-96';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-97';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Hit' AND a.pokemon_id = 'xy1-98';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Hit' AND a.pokemon_id = 'xy1-98';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Hit' AND a.pokemon_id = 'xy1-98';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rage' AND a.pokemon_id = 'xy1-99';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Endeavor' AND a.pokemon_id = 'xy1-99';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Endeavor' AND a.pokemon_id = 'xy1-99';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Endeavor' AND a.pokemon_id = 'xy1-99';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Take Down' AND a.pokemon_id = 'xy1-100';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Seething Anger' AND a.pokemon_id = 'xy1-100';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Seething Anger' AND a.pokemon_id = 'xy1-100';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Seething Anger' AND a.pokemon_id = 'xy1-100';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Glare' AND a.pokemon_id = 'xy1-101';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Second Bite' AND a.pokemon_id = 'xy1-101';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Second Bite' AND a.pokemon_id = 'xy1-101';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Aerial Ace' AND a.pokemon_id = 'xy1-102';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Aerial Ace' AND a.pokemon_id = 'xy1-102';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wing Attack' AND a.pokemon_id = 'xy1-103';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wing Attack' AND a.pokemon_id = 'xy1-103';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wing Attack' AND a.pokemon_id = 'xy1-103';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Heal Bell' AND a.pokemon_id = 'xy1-104';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tail Whap' AND a.pokemon_id = 'xy1-104';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Salon' AND a.pokemon_id = 'xy1-105';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fake Out' AND a.pokemon_id = 'xy1-105';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Fake Out' AND a.pokemon_id = 'xy1-105';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hyper Fang' AND a.pokemon_id = 'xy1-106';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hyper Fang' AND a.pokemon_id = 'xy1-106';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Headbutt' AND a.pokemon_id = 'xy1-107';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Double Headbutt' AND a.pokemon_id = 'xy1-107';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hypno Headbutt' AND a.pokemon_id = 'xy1-107';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hypno Headbutt' AND a.pokemon_id = 'xy1-107';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Hypno Headbutt' AND a.pokemon_id = 'xy1-107';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tackle' AND a.pokemon_id = 'xy1-108';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-108';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-108';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-109';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite' AND a.pokemon_id = 'xy1-109';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jump On' AND a.pokemon_id = 'xy1-109';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jump On' AND a.pokemon_id = 'xy1-109';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jump On' AND a.pokemon_id = 'xy1-109';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite Off' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite Off' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Bite Off' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wild Barking' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wild Barking' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wild Barking' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Wild Barking' AND a.pokemon_id = 'xy1-110';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dig' AND a.pokemon_id = 'xy1-111';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dig' AND a.pokemon_id = 'xy1-111';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Pickup' AND a.pokemon_id = 'xy1-112';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Pickup' AND a.pokemon_id = 'xy1-112';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dig' AND a.pokemon_id = 'xy1-112';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dig' AND a.pokemon_id = 'xy1-112';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Dig' AND a.pokemon_id = 'xy1-112';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Me First' AND a.pokemon_id = 'xy1-113';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Peck' AND a.pokemon_id = 'xy1-113';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Peck' AND a.pokemon_id = 'xy1-113';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Cutoff' AND a.pokemon_id = 'xy1-114';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Cutoff' AND a.pokemon_id = 'xy1-114';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Cutoff' AND a.pokemon_id = 'xy1-114';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Poison Powder' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Grass' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Jungle Hammer' AND a.pokemon_id = 'xy1-141';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rapid Spin' AND a.pokemon_id = 'xy1-142';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Rapid Spin' AND a.pokemon_id = 'xy1-142';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-142';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-142';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Water' FROM attacks a
WHERE a.name = 'Splash Bomb' AND a.pokemon_id = 'xy1-142';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Energy Glide' AND a.pokemon_id = 'xy1-143';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Lightning' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-143';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-143';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Electron Crush' AND a.pokemon_id = 'xy1-143';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Evil Ball' AND a.pokemon_id = 'xy1-144';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Evil Ball' AND a.pokemon_id = 'xy1-144';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Darkness' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-144';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-144';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Y Cyclone' AND a.pokemon_id = 'xy1-144';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Joust' AND a.pokemon_id = 'xy1-145';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Joust' AND a.pokemon_id = 'xy1-145';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-145';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Metal' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-145';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Tailspin Piledriver' AND a.pokemon_id = 'xy1-145';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'Break Through' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Fairy' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-146';

INSERT INTO attack_costs (attack_id, cost)
SELECT a.id, 'Colorless' FROM attacks a
WHERE a.name = 'X Blast' AND a.pokemon_id = 'xy1-146';


