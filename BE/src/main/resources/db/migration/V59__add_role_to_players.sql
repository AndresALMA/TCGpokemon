-- Adds role support to players. Default is PLAYER; promote to ADMIN manually via SQL.
ALTER TABLE players ADD COLUMN role VARCHAR(20) NOT NULL DEFAULT 'PLAYER';
