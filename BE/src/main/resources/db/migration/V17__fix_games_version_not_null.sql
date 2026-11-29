-- V17: Enforce NOT NULL on games.version and set its default to 0
--
-- WHY: V8 added `version BIGINT` as a nullable column. V14 added it again with
-- IF NOT EXISTS (also nullable). Any game row created before this column existed
-- has version = NULL. When Hibernate loads such a row via @Version Long version,
-- it holds null in the entity. On the next save it generates:
--   UPDATE games SET ... WHERE id = ? AND version = NULL
-- which never matches (NULL = NULL is false in SQL), causing a
-- StaleObjectStateException / OptimisticLockException on every first update.
--
-- Fix: backfill all NULL version values to 0, enforce NOT NULL, and add a DEFAULT
-- so future rows created outside JPA (e.g., raw SQL in tests) also start at 0.

UPDATE games SET version = 0 WHERE version IS NULL;
ALTER TABLE games ALTER COLUMN version SET NOT NULL;
ALTER TABLE games ALTER COLUMN version SET DEFAULT 0;
