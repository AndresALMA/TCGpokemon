-- V70: Terminate all non-finished games to start with a clean slate.
-- Existing WAITING/SETUP/ACTIVE games from test sessions cause stale matchmaking
-- and rejoin redirects after the position-fix deploy. Setting them all to FINISHED
-- prevents lobby from redirecting players into ghost games.
UPDATE games
SET status = 'FINISHED'
WHERE status IN ('WAITING', 'SETUP', 'ACTIVE');
