-- V14: add optimistic-lock column to games if it was not applied by the modified V8.
-- Safe to run on both fresh and existing databases (IF NOT EXISTS guard).
ALTER TABLE games ADD COLUMN IF NOT EXISTS version BIGINT;
