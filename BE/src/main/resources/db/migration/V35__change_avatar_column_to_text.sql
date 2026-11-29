-- Alter avatar column to TEXT to support long base64 SVG data URLs
ALTER TABLE players ALTER COLUMN avatar TYPE TEXT;
