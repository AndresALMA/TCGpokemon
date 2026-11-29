-- V40: Seed "Charizard EX Fire" deck for player 2 to enable player-vs-player (PvP) testing.
-- Copies the exact 60 cards and positions from player 1's deck.

INSERT INTO decks (name, player_id, is_public)
SELECT 'Charizard EX Fire', 2, true
WHERE NOT EXISTS (
    SELECT 1 FROM decks WHERE name = 'Charizard EX Fire' AND player_id = 2
);

INSERT INTO deck_cards (deck_id, card_id, position)
SELECT 
    (SELECT id FROM decks WHERE name = 'Charizard EX Fire' AND player_id = 2), 
    dc.card_id, 
    dc.position
FROM deck_cards dc
WHERE dc.deck_id = (SELECT id FROM decks WHERE name = 'Charizard EX Fire' AND player_id = 1)
  AND NOT EXISTS (
      SELECT 1 FROM deck_cards WHERE deck_id = (SELECT id FROM decks WHERE name = 'Charizard EX Fire' AND player_id = 2)
  );
