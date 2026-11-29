-- Fase 2 (Mascotas 3D): vínculo con la cuenta del sitio externo pokemon.lmstores.com.
-- Nullable y único: el TPI sigue funcionando standalone (modo invitado) cuando no viene de ahí.

ALTER TABLE players ADD COLUMN external_user_id VARCHAR(255) UNIQUE;
CREATE INDEX idx_players_external_user_id ON players(external_user_id);
